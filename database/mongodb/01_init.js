// =====================================================================
//  MongoDB - Bitácora de cambios (base de datos NO relacional)
// ---------------------------------------------------------------------
//  Guarda un documento por cada operación CRUD que se haga en el sistema
//  (quién, cuándo, qué entidad y cómo estaba antes / después). Es un
//  registro de solo inserción, de esquema flexible y de mucho volumen:
//  justo el caso donde una base documental encaja mejor que una tabla.
//
//  Orden pensado para fallar de forma segura: primero la colección con su
//  validación, después el rol y al final el usuario. Si algo falla antes,
//  el usuario de la aplicación no llega a existir.
//
//  El contenedor ejecuta este archivo con mongosh solo la primera vez,
//  cuando el volumen está vacío. Usuario y clave vienen del .env.
// =====================================================================

const dbName = process.env.MONGO_INITDB_DATABASE || 'practicas_auditoria';
const appUser = process.env.MONGO_APP_USER;
const appPassword = process.env.MONGO_APP_PASSWORD;

if (!appUser || !appPassword) {
  throw new Error('Faltan MONGO_APP_USER o MONGO_APP_PASSWORD en el .env');
}

// Base principal y base de PRUEBAS (<base>_test): las pruebas automáticas
// escriben en la segunda para no ensuciar la bitácora de desarrollo.
const bases = [dbName, `${dbName}_test`];

for (const nombreBase of bases) {
  prepararBase(db.getSiblingDB(nombreBase), nombreBase);
}

// 4) Usuario de la aplicación, al final. Vive en la base principal y tiene
//    el rol restringido en ambas bases.
db.getSiblingDB(dbName).createUser({
  user: appUser,
  pwd: appPassword,
  roles: bases.map((nombreBase) => ({ role: 'bitacoraSoloInsertar', db: nombreBase })),
});

print(`Bases ${bases.join(' y ')} inicializadas: bitacora_cambios, rol bitacoraSoloInsertar y usuario de aplicación creados.`);

/** Crea la colección validada, sus índices y el rol restringido en una base. */
function prepararBase(auditoriaDb, nombreBase) {
  // 1) Colección con validación de esquema: rechaza documentos incompletos
  auditoriaDb.createCollection('bitacora_cambios', {
    validator: {
      $jsonSchema: {
        bsonType: 'object',
        required: ['entidad', 'entidadId', 'operacion', 'usuario', 'fecha'],
        properties: {
          entidad:         { bsonType: 'string', description: 'Nombre de la entidad (ej. Practica)' },
          entidadId:       { bsonType: ['long', 'int'], description: 'Id del registro afectado' },
          operacion:       { enum: ['CREAR', 'ACTUALIZAR', 'ELIMINAR'] },
          usuario:         { bsonType: 'string', description: 'Usuario que hizo el cambio' },
          rol:             { enum: ['ESTUDIANTE', 'PROFESOR', 'SISTEMA'] },
          fecha:           { bsonType: 'date' },
          // Nunca guardar aquí datos sensibles (p. ej. password_hash)
          datosAnteriores: { bsonType: ['object', 'null'] },
          datosNuevos:     { bsonType: ['object', 'null'] },
        },
      },
    },
    validationLevel: 'strict',
    validationAction: 'error',
  });

  // 2) Índices para las consultas típicas: historial de un registro y acciones de un usuario
  auditoriaDb.bitacora_cambios.createIndex({ entidad: 1, entidadId: 1, fecha: -1 }, { name: 'idx_entidad_fecha' });
  auditoriaDb.bitacora_cambios.createIndex({ usuario: 1, fecha: -1 }, { name: 'idx_usuario_fecha' });

  // 3) Rol a medida: solo leer e insertar en la bitácora. Sin update, remove
  //    ni drop, así ni un fallo de la aplicación ni una inyección pueden
  //    borrar o reescribir el historial. (El rol estándar readWrite sí lo permitiría.)
  auditoriaDb.createRole({
    role: 'bitacoraSoloInsertar',
    privileges: [
      { resource: { db: nombreBase, collection: 'bitacora_cambios' }, actions: ['find', 'insert'] },
    ],
    roles: [],
  });
}
