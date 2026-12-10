-- =====================================================================
--  Datos de prueba (ficticios) - Sistema de Prácticas Profesionales
-- ---------------------------------------------------------------------
--  Todos los nombres, RUT, correos y teléfonos son inventados.
--  Los RUT tienen dígito verificador válido para pasar la validación
--  de la aplicación.
--
--  No se cargan USUARIOS aquí: la aplicación los creará al iniciar con
--  contraseñas tomadas de variables de entorno (nunca en el código).
-- =====================================================================

SET search_path TO practicas;

-- ---------------------------------------------------------------------
-- Carreras (especialidades técnico-profesionales)
-- ---------------------------------------------------------------------
INSERT INTO carrera (id, codigo, nombre, creado_por, modificado_por) VALUES
    (1, 'PROG', 'Técnico en Programación',        'sistema', 'sistema'),
    (2, 'ELEC', 'Técnico en Electricidad',        'sistema', 'sistema'),
    (3, 'MECA', 'Técnico en Mecánica Automotriz', 'sistema', 'sistema'),
    (4, 'CONT', 'Técnico en Contabilidad',        'sistema', 'sistema'),
    (5, 'ADMI', 'Técnico en Administración',      'sistema', 'sistema');

-- ---------------------------------------------------------------------
-- Empresas
-- ---------------------------------------------------------------------
INSERT INTO empresa (id, rut, razon_social, rubro, direccion, comuna, telefono, email, sitio_web, creado_por, modificado_por) VALUES
    (1, '76123456-0', 'Soluciones Digitales Andes SpA', 'Desarrollo de software',
        'Av. Providencia 1234, oficina 501', 'Providencia', '+56 2 2345 6789',
        'contacto@andes.example.com', 'https://andes.example.com', 'sistema', 'sistema'),
    (2, '77654321-7', 'Electro Servicios del Sur Ltda.', 'Instalaciones eléctricas',
        'Calle Los Aromos 455', 'San Bernardo', '+56 2 2876 5432',
        'rrhh@electrosur.example.com', NULL, 'sistema', 'sistema'),
    (3, '78901234-2', 'Automotriz Cordillera S.A.', 'Mantención automotriz',
        'Av. Vicuña Mackenna 7890', 'La Florida', '+56 2 2456 7890',
        'taller@cordillera.example.com', NULL, 'sistema', 'sistema');

-- ---------------------------------------------------------------------
-- Personas (tabla base de la herencia)
--   1-3 estudiantes, 4-5 profesores, 6-8 jefes directos
-- ---------------------------------------------------------------------
INSERT INTO persona (id, tipo_persona, rut, nombres, apellido_paterno, apellido_materno, email, telefono, creado_por, modificado_por) VALUES
    (1, 'ESTUDIANTE',   '21345678-4', 'Valentina Andrea', 'Soto',      'Muñoz',  'valentina.soto@alumnos.example.com',  '+56 9 8765 4321', 'sistema', 'sistema'),
    (2, 'ESTUDIANTE',   '21876543-2', 'Matías Ignacio',   'Fuentes',   'Araya',  'matias.fuentes@alumnos.example.com',  '+56 9 7654 3210', 'sistema', 'sistema'),
    (3, 'ESTUDIANTE',   '22109876-5', 'Camila Fernanda',  'Reyes',     'Pino',   'camila.reyes@alumnos.example.com',    '+56 9 6543 2109', 'sistema', 'sistema'),
    (4, 'PROFESOR',     '12456789-0', 'Patricia Elena',   'Morales',   'Vega',   'patricia.morales@colegio.example.com', '+56 9 5432 1098', 'sistema', 'sistema'),
    (5, 'PROFESOR',     '13987654-7', 'Rodrigo Esteban',  'Contreras', 'Díaz',   'rodrigo.contreras@colegio.example.com', '+56 9 4321 0987', 'sistema', 'sistema'),
    (6, 'JEFE_DIRECTO', '15234567-4', 'Andrés Felipe',    'Salinas',   'Rojas',  'andres.salinas@andes.example.com',    '+56 9 3210 9876', 'sistema', 'sistema'),
    (7, 'JEFE_DIRECTO', '16789012-1', 'Carolina Paz',     'Vidal',     'Toro',   'carolina.vidal@electrosur.example.com', '+56 9 2109 8765', 'sistema', 'sistema'),
    (8, 'JEFE_DIRECTO', NULL,         'Felipe Antonio',   'Navarro',   'Lagos',  'felipe.navarro@cordillera.example.com', '+56 9 1098 7654', 'sistema', 'sistema');

-- Subclases
INSERT INTO estudiante (id, carrera_id, fecha_nacimiento, direccion, anio_egreso) VALUES
    (1, 1, '2007-04-15', 'Pasaje Las Lilas 321, Puente Alto', 2025),
    (2, 2, '2007-09-02', 'Av. Concha y Toro 1500, Puente Alto', 2025),
    (3, 3, '2008-01-20', 'Calle El Roble 88, La Florida',      2026);

INSERT INTO profesor (id, especialidad, departamento) VALUES
    (4, 'Programación y Bases de Datos',    'Informática'),
    (5, 'Electricidad y Mecánica Industrial', 'Área Técnica Industrial');

INSERT INTO jefe_directo (id, empresa_id, cargo) VALUES
    (6, 1, 'Líder de Desarrollo'),
    (7, 2, 'Supervisora de Terreno'),
    (8, 3, 'Jefe de Taller');

-- ---------------------------------------------------------------------
-- Prácticas
-- ---------------------------------------------------------------------
INSERT INTO practica (id, estudiante_id, empresa_id, jefe_directo_id, profesor_id,
                      fecha_inicio, fecha_termino, descripcion_actividades, estado, observaciones,
                      creado_por, modificado_por) VALUES
    (1, 1, 1, 6, 4, '2026-08-03', '2026-11-27',
        'Desarrollo de mantenedores web en Java, pruebas unitarias y apoyo en la documentación técnica del sistema de inventario.',
        'FINALIZADA', 'Práctica aprobada con evaluación destacada del jefe directo.', 'sistema', 'sistema'),
    (2, 2, 2, 7, 5, '2026-10-05', '2027-01-29',
        'Apoyo en instalaciones eléctricas domiciliarias, lectura de planos y mantención de tableros de distribución.',
        'EN_CURSO', NULL, 'sistema', 'sistema'),
    (3, 3, 3, 8, 5, '2027-01-04', '2027-04-30',
        'Diagnóstico de fallas, mantención preventiva de vehículos livianos y registro de órdenes de trabajo.',
        'PLANIFICADA', 'Pendiente firma del convenio con la empresa.', 'sistema', 'sistema');

-- ---------------------------------------------------------------------
-- Las filas se insertaron con id explícito: se adelanta cada secuencia de
-- IDENTITY al máximo actual para que los próximos INSERT no choquen.
-- ---------------------------------------------------------------------
SELECT setval(pg_get_serial_sequence('practicas.carrera', 'id'),  (SELECT max(id) FROM carrera));
SELECT setval(pg_get_serial_sequence('practicas.empresa', 'id'),  (SELECT max(id) FROM empresa));
SELECT setval(pg_get_serial_sequence('practicas.persona', 'id'),  (SELECT max(id) FROM persona));
SELECT setval(pg_get_serial_sequence('practicas.practica', 'id'), (SELECT max(id) FROM practica));
