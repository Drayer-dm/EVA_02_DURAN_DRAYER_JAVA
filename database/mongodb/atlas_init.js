// =====================================================================
//  Producción (MongoDB Atlas): colección de la bitácora
// ---------------------------------------------------------------------
//  En Atlas los usuarios y roles se crean en el panel web (Database Access),
//  no con comandos. Este script solo crea la colección con su validación
//  $jsonSchema y sus índices, igual que 01_init.js en local.
//
//  Ejecutarlo UNA vez con un usuario administrador de Atlas, por ejemplo
//  usando el mongosh que trae el contenedor local (la URI no queda guardada):
//
//    docker exec -i practicas-mongo mongosh "mongodb+srv://ADMIN@CLUSTER/practicas_auditoria" < database/mongodb/atlas_init.js
//
//  (o pegar su contenido en la pestaña "mongosh" del panel de Atlas).
// =====================================================================

const auditoriaDb = db.getSiblingDB('practicas_auditoria');

if (auditoriaDb.getCollectionNames().includes('bitacora_cambios')) {
  print('La colección bitacora_cambios ya existe: no se modifica.');
} else {
  auditoriaDb.createCollection('bitacora_cambios', {
    validator: {
      $jsonSchema: {
        bsonType: 'object',
        required: ['entidad', 'entidadId', 'operacion', 'usuario', 'fecha'],
        properties: {
          entidad:         { bsonType: 'string' },
          entidadId:       { bsonType: ['long', 'int'] },
          operacion:       { enum: ['CREAR', 'ACTUALIZAR', 'ELIMINAR'] },
          usuario:         { bsonType: 'string' },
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
  auditoriaDb.bitacora_cambios.createIndex({ entidad: 1, entidadId: 1, fecha: -1 }, { name: 'idx_entidad_fecha' });
  auditoriaDb.bitacora_cambios.createIndex({ usuario: 1, fecha: -1 }, { name: 'idx_usuario_fecha' });
  print('Colección bitacora_cambios creada con su validación e índices.');
}
