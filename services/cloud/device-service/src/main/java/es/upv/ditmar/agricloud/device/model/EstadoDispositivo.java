package es.upv.ditmar.agricloud.device.model;

public enum EstadoDispositivo {
    REGISTRADO,    // recién creado, sin configurar
    CONFIGURADO,   // umbrales asignados, listo para activar
    ACTIVO,        // enviando/recibiendo datos
    INACTIVO,      // desactivado manualmente
    FALLO          // error detectado
}