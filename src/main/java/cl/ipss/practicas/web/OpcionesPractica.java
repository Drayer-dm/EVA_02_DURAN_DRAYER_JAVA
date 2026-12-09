package cl.ipss.practicas.web;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

import cl.ipss.practicas.model.entity.Empresa;
import cl.ipss.practicas.model.enums.EstadoPractica;
import cl.ipss.practicas.service.EmpresaService;
import cl.ipss.practicas.service.EstudianteService;
import cl.ipss.practicas.service.JefeDirectoService;
import cl.ipss.practicas.service.ProfesorService;
import cl.ipss.practicas.web.dto.GrupoOpciones;
import cl.ipss.practicas.web.dto.Opcion;

/**
 * Arma las opciones de los combos del formulario de práctica. Entrega solo id y
 * nombre: los datos personales (RUT, correo, teléfono) nunca llegan al HTML de un combo.
 */
@Component
public class OpcionesPractica {

	private final EstudianteService estudiantes;
	private final EmpresaService empresas;
	private final JefeDirectoService jefes;
	private final ProfesorService profesores;
	private final MessageSource mensajes;

	public OpcionesPractica(EstudianteService estudiantes, EmpresaService empresas, JefeDirectoService jefes,
			ProfesorService profesores, MessageSource mensajes) {
		this.estudiantes = estudiantes;
		this.empresas = empresas;
		this.jefes = jefes;
		this.profesores = profesores;
		this.mensajes = mensajes;
	}

	/** Solo para el profesor (el servicio lo exige). Muestra nombre y carrera. */
	public List<Opcion> estudiantes() {
		return estudiantes.listar().stream()
				.map(e -> new Opcion(e.getId().toString(), e.getNombreCompleto() + " · " + e.getCarrera().getNombre()))
				.toList();
	}

	public List<Opcion> empresas() {
		return empresas.listar().stream()
				.map(e -> new Opcion(e.getId().toString(), e.getRazonSocial()))
				.toList();
	}

	/** Jefes directos agrupados por empresa; las empresas sin jefes no aparecen. */
	public List<GrupoOpciones> jefesPorEmpresa() {
		List<GrupoOpciones> grupos = new ArrayList<>();
		for (Empresa empresa : empresas.listar()) {
			List<Opcion> opciones = jefes.listarPorEmpresa(empresa.getId()).stream()
					.map(j -> new Opcion(j.getId().toString(), j.getNombreCompleto() + " · " + j.getCargo()))
					.toList();
			if (!opciones.isEmpty()) {
				grupos.add(new GrupoOpciones(empresa.getRazonSocial(), opciones));
			}
		}
		return grupos;
	}

	public List<Opcion> profesores() {
		return profesores.listar().stream()
				.map(p -> new Opcion(p.getId().toString(), p.getNombreCompleto()))
				.toList();
	}

	/** Estados con el texto de messages.properties. */
	public List<Opcion> estados() {
		return Arrays.stream(EstadoPractica.values())
				.map(e -> new Opcion(e.name(),
						mensajes.getMessage("estado." + e.name(), null, e.name(), LocaleContextHolder.getLocale())))
				.toList();
	}
}
