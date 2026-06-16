package es.upv.ditmar.agricloud.aimodel.model;

public enum ModelEstado {
    SUBIDO,      // recién subido, no activo
    ACTIVO,      // versión activa — la que se distribuye al edge
    DEPRECADO    // versión antigua — ya no se distribuye
}
 
