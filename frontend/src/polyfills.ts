// sockjs-client (dependencia de @stomp/stompjs para el fallback de SockJS)
// asume un entorno Node.js y referencia `global`, que no existe en el
// navegador con los bundlers modernos (esbuild ya no lo polyfillea solo,
// a diferencia de Webpack en versiones viejas de Angular). Este archivo
// debe cargarse ANTES que cualquier otro código de la app.
(window as unknown as { global: Window }).global = window;
