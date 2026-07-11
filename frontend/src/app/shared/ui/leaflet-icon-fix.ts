import * as L from 'leaflet';

// Los iconos por defecto de Leaflet se rompen con bundlers modernos si no se
// referencian explícitamente. Los assets viven en public/leaflet/ (copiados
// de node_modules/leaflet/dist/images) y se sirven desde la raíz del build.
L.Icon.Default.mergeOptions({
  iconRetinaUrl: '/leaflet/marker-icon-2x.png',
  iconUrl: '/leaflet/marker-icon.png',
  shadowUrl: '/leaflet/marker-shadow.png',
});
