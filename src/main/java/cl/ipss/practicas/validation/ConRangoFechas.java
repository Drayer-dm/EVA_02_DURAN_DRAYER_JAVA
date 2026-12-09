package cl.ipss.practicas.validation;

import java.time.LocalDate;

/**
 * Objeto con un rango de fechas (inicio y término). Permite que
 * {@link FechasPracticaValidas} sirva tanto para la entidad Practica como
 * para el formulario de práctica.
 */
public interface ConRangoFechas {

	LocalDate getFechaInicio();

	LocalDate getFechaTermino();
}
