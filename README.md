# Productos similares

La aplicación requiere Java 21 o superior. Desde esta carpeta, ejecuta `./mvnw spring-boot:run` en WSL o `.\mvnw.cmd spring-boot:run` en PowerShell.

```bash
curl http://localhost:5000/product/1/similar
```

La aplicación consulta el simulador en `http://localhost:3001`. Si WSL necesita la IP de Windows para llegar a Docker, define `PRODUCTS_BASE_URL=http://<ip-de-windows>:3001` al arrancar. Para ejecutar k6 desde Docker Desktop, el puerto 5000 de la aplicación debe ser accesible desde el contenedor a través de `host.docker.internal`. Si el reenvío desde WSL no está disponible, ejecuta la aplicación en Windows.

Los detalles se solicitan en paralelo y se devuelven en el orden de similitud. Cada consulta dispone de 500 ms para conectar y 2 s para leer. Estos valores se pueden ajustar con `PRODUCTS_CONNECT_TIMEOUT` y `PRODUCTS_READ_TIMEOUT`.

- La respuesta es `404` si la consulta de IDs devuelve `404` para el producto solicitado.
- Los detalles ausentes se omiten. Si algunos detalles fallan y otros están disponibles, se devuelven los disponibles con `200`. Una lista sin IDs o formada solo por detalles ausentes devuelve `200` con `[]`.
- Si un fallo impide obtener la lista de IDs o deja la respuesta sin detalles disponibles, la API devuelve `504` ante un timeout o `502` ante otro fallo del simulador.

Ejecuta `./mvnw test` para probar la API sin Docker. Para la prueba de carga, ejecuta `docker compose run --rm k6 run scripts/test.js` desde `backendDevTest` con la aplicación en marcha.
