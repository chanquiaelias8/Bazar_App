package com.proyect.Bazar.security;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;

/**
 * Rate limiting por IP con bucket4j (algoritmo token bucket).
 *
 * Token bucket y no "contador por ventana fija": la ventana fija permite el
 * problema del borde (60 requests al final de un minuto + 60 al principio del
 * siguiente = 120 en dos segundos). El bucket se recarga de forma continua
 * (refillGreedy), así que el promedio se sostiene y el ráfaga máxima queda
 * acotada por la capacidad.
 *
 * Dos presupuestos separados: uno para lecturas y otro, mucho más chico, para
 * escrituras. Un scraper de GETs es molesto; alguien probando API keys contra los
 * POST es el ataque real, y ahí el límite bajo funciona como freno de fuerza bruta
 * complementando al ApiKeyFilter.
 *
 * Los buckets viven en memoria del proceso. Con una sola instancia alcanza; si
 * escalaras a varias réplicas cada una tendría su propio contador y el límite
 * efectivo se multiplicaría por la cantidad de instancias. La solución ahí es el
 * backend distribuido de bucket4j (Redis/Hazelcast), fuera de alcance para esto.
 */
public class RateLimitFilter extends OncePerRequestFilter {

    private final int readCapacity;
    private final int writeCapacity;
    private final Duration period;
    private final boolean trustProxyHeaders;
    private final JsonErrorWriter errorWriter;

    /**
     * Caffeine y no un ConcurrentHashMap pelado: sin expiración, el mapa crece una
     * entrada por cada IP que toque la API y nunca libera nada. Es una fuga de
     * memoria lenta pero segura, y además un vector de DoS trivial (basta rotar
     * IPs de origen). expireAfterAccess descarta el bucket de una IP inactiva.
     */
    private final Cache<String, Bucket> buckets = Caffeine.newBuilder()
            .expireAfterAccess(Duration.ofMinutes(10))
            .maximumSize(50_000)
            .build();

    public RateLimitFilter(int readCapacity, int writeCapacity, Duration period,
                           boolean trustProxyHeaders, JsonErrorWriter errorWriter) {
        this.readCapacity = readCapacity;
        this.writeCapacity = writeCapacity;
        this.period = period;
        this.trustProxyHeaders = trustProxyHeaders;
        this.errorWriter = errorWriter;
    }

    /** El preflight de CORS no gasta cupo: no es una llamada real a la API. */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return HttpMethod.OPTIONS.matches(request.getMethod());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        boolean escritura = esEscritura(request.getMethod());
        // La clase va en la clave para que lecturas y escrituras no compartan bucket.
        String clave = (escritura ? "W:" : "R:") + resolverIp(request);
        int capacidad = escritura ? writeCapacity : readCapacity;

        Bucket bucket = buckets.get(clave, k -> nuevoBucket(capacidad));
        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);

        // Headers informativos: le permiten al cliente autorregularse en vez de
        // seguir golpeando hasta comerse el 429.
        response.setHeader("X-RateLimit-Limit", String.valueOf(capacidad));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(Math.max(0, probe.getRemainingTokens())));

        if (!probe.isConsumed()) {
            long esperaSegundos = Math.max(1, probe.getNanosToWaitForRefill() / 1_000_000_000L);
            response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(esperaSegundos));
            errorWriter.write(request, response, HttpStatus.TOO_MANY_REQUESTS,
                    "Demasiadas solicitudes. Reintentá en " + esperaSegundos + " segundos.");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private Bucket nuevoBucket(int capacidad) {
        Bandwidth limite = Bandwidth.builder()
                .capacity(capacidad)
                .refillGreedy(capacidad, period)
                .build();
        return Bucket.builder().addLimit(limite).build();
    }

    private boolean esEscritura(String metodo) {
        return HttpMethod.POST.matches(metodo)
                || HttpMethod.PUT.matches(metodo)
                || HttpMethod.PATCH.matches(metodo)
                || HttpMethod.DELETE.matches(metodo);
    }

    /**
     * Detrás de un proxy (Render, Railway, Fly, un nginx propio) getRemoteAddr()
     * devuelve la IP del proxy, igual para todos: el límite quedaría compartido por
     * todo el planeta y la API se autobloquearía. Ahí hay que leer X-Forwarded-For.
     *
     * Pero X-Forwarded-For lo puede falsificar cualquiera si nadie lo sanitiza, y
     * entonces el límite se saltea rotando el header. Por eso está detrás de un
     * flag: solo se confía cuando REALMENTE hay un proxy adelante que reescribe
     * ese header. En local, con el flag apagado, se usa getRemoteAddr().
     *
     * El primer valor de la lista es el cliente original; el resto son los saltos
     * intermedios.
     */
    private String resolverIp(HttpServletRequest request) {
        if (trustProxyHeaders) {
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                int coma = forwarded.indexOf(',');
                return (coma > 0 ? forwarded.substring(0, coma) : forwarded).trim();
            }
        }
        return request.getRemoteAddr();
    }
}
