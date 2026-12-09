package cl.ipss.practicas.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Activa la auditoría de Spring Data JPA (creado_en, modificado_en, etc.).
 * Está separada de la clase principal para que las pruebas de repositorio
 * puedan importarla de forma explícita.
 *
 * <p>Zona horaria: en Java las fechas se manejan en la hora local del
 * servidor y Hibernate las convierte a UTC al guardar y de vuelta al leer
 * ({@code hibernate.jdbc.time_zone=UTC} en application.properties). Por eso
 * aquí se usa el proveedor de fecha por defecto: si se generara la hora ya en
 * UTC, Hibernate la convertiría por segunda vez.</p>
 */
@Configuration
@EnableJpaAuditing(auditorAwareRef = "auditorAware")
public class AuditoriaConfig {
}
