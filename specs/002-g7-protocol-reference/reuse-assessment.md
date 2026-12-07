# Evaluación de reutilización

Fecha: 2026-10-29. Seis grupos de candidatos. Evidencia: archivos y avisos observados; recomendaciones e implicaciones son inferencias condicionadas. No se adopta licencia, copia código ni publica una obra combinada.

## Condiciones comunes

Las cabeceras de DexGattCallback, SensorBluetooth, SuperGattCallback y los archivos propios dexcom/ecJPake.cpp, ecJPake.hpp, java.cpp, types.hpp y DexContext.hpp atribuyen el programa a Jaap Korthals Altes y declaran GPL versión 3 o posterior. El texto GPLv3 está fijado en [SRC-12](sources.md#src-12) y [SRC-22](sources.md#src-22). No se identificó en esos archivos una excepción que convierta una adaptación en permisiva.

- Uso privado: la [FAQ oficial GNU](https://www.gnu.org/licenses/gpl-faq.en.html#GPLRequireSourcePostedPublic) distingue modificación/uso privado de distribución y no exige publicar por el mero uso privado. No resuelve derechos de materiales ajenos incrustados.
- Incorporación/adaptación: las secciones 4 y 5 requieren, en las formas cubiertas de entrega, conservación de avisos, licencia, identificación de modificaciones/fecha y condiciones de obra modificada. Traducir a Kotlin no acredita independencia de una adaptación. No se concluye una licencia global para WearG7.
- Distribución: secciones 4, 5 y 6 incluyen avisos, licencia y código fuente correspondiente según la forma de entrega cubierta. Debe elegirse una vía concreta y satisfacerla antes de distribuir; enlazar el repositorio original no sustituye esos requisitos.
- Las cabeceras OpenSSL tienen avisos propios. [Bouncy Castle](https://www.bouncycastle.org/about/license/) describe MIT y conservación de avisos, pero esa página no acredita por sí sola el artefacto exacto 1.85.2. Fuentes: [SRC-11](sources.md#src-11), [SRC-17](sources.md#src-17), [UNC-05](uncertainties.md#unc-05).

## REU-01

- Alcance/origen: descubrimiento, selección, CCCD y orden de operaciones, [SRC-01](sources.md#src-01), [SRC-04](sources.md#src-04), [SRC-05](sources.md#src-05); hallazgos CMP-01 a CMP-04 de [comparison.md](comparison.md).
- Licencia/avisos: cabeceras GPL-3.0-or-later, atribución y ausencia de garantía; SRC-12.
- Dependencias: Android BLE, scheduler y clases de Juggluco; el callback base incluye alarmas y otros sensores ajenos al MVP. No se propone arrastrarlo completo.
- Uso/incorporación/distribución: condiciones comunes para una adaptación; documentar procedencia y cambios y resolver obligaciones antes de distribuir.
- Recomendación: **adaptar**, manteniendo la separación Kotlin actual. Motivo: secuencia trazable, pero arquitectura y recuperación diferentes. La coincidencia de UUID no demuestra copia histórica.
- Pendientes: [UNC-05](uncertainties.md#unc-05) para adopción/licencias y UNC-01 para validación física.

## REU-02

- Alcance/origen: J-PAKE, paquetes y AES, [SRC-02](sources.md#src-02), [SRC-03](sources.md#src-03), [SRC-07](sources.md#src-07), [SRC-15](sources.md#src-15), [SRC-18](sources.md#src-18), [SRC-19](sources.md#src-19), [SRC-20](sources.md#src-20); CMP-05 a CMP-09.
- Licencia/avisos: GPL-3.0-or-later en archivos propios; no confundirlos con headers OpenSSL.
- Dependencias: curvas, hash, AES, JNI y carga dinámica en la referencia. Preferir contrastar/adaptar sobre utilidades Kotlin existentes, sin presuponer que desaparecen condiciones de adaptación.
- Uso/incorporación/distribución: condiciones GPL comunes para partes derivadas; revisar avisos y fuente correspondiente. No incorporar el runtime nativo solo para imitar la referencia.
- Recomendación: **adaptar**, condicionada a resolver hash, padding, verificación y nonce con evidencia independiente. Motivo: hay errores observados que no deben trasladarse.
- Pendientes: [UNC-02](uncertainties.md#unc-02), [UNC-03](uncertainties.md#unc-03), [UNC-07](uncertainties.md#unc-07), además de [UNC-05](uncertainties.md#unc-05).

## REU-03

- Alcance/origen: certificados y firma, tabla certs de SRC-01 y mkkeyC/getchallenge de SRC-02; [CMP-10](comparison.md#cmp-10).
- Licencia/avisos: el código contenedor tiene aviso GPL-3.0-or-later; no acredita procedencia, titularidad ni permiso independiente del material fijo incorporado. No se reproducen bytes, claves ni bloques de certificados.
- Dependencias: certificados, material de firma, SHA-256/ECDSA y formato de desafío; necesidad por variante todavía pendiente.
- Uso/incorporación/distribución: no hay conclusión favorable para copiar ese material por el aviso GPL del archivo. El uso privado no resuelve su origen por sí solo; se necesitan permisos/procedencia o alternativa técnica verificable.
- Recomendación: **investigar**; incorporación literal bloqueada. Motivo y vía de resolución: [UNC-04](uncertainties.md#unc-04); validez de mensajes en UNC-06.
- Decisión afectada: cómo completar esta rama sin material no justificado; no se promete finalizar autenticación basándose únicamente en Juggluco.

## REU-04

- Alcance/origen: estructura/procesamiento de primera glucosa, [SRC-03](sources.md#src-03), dispatch de SRC-01; [CMP-12](comparison.md#cmp-12) y [CMP-13](comparison.md#cmp-13--parser-de-glucosa-y-validación).
- Licencia/avisos: GPL-3.0-or-later; condiciones comunes si se adapta el código. Este estudio describe estructura, no incorpora funciones completas.
- Dependencias: JNI, SensorGlucoseData, tiempo del sensor, almacenamiento y broadcasting/backup. No se proponen historial, predicciones visibles ni broadcasting para recibir la primera lectura.
- Uso/incorporación/distribución: aislar lo necesario, conservando procedencia/modificaciones en una adaptación y resolviendo condiciones antes de distribución; no declarar exención por traducir.
- Recomendación: **adaptar** sobre el parser separado existente, con validación independiente de unidades/campos/rechazos. No copiar reinterpret_cast ni filtros incompletos como autoridad externa.
- Pendientes: [UNC-06](uncertainties.md#unc-06), [UNC-05](uncertainties.md#unc-05), prueba física UNC-01.

## REU-05

- Alcance/origen: arquitectura y componentes ya locales, [SRC-L01](sources.md#src-l01) a [SRC-L10](sources.md#src-l10); CMP-02/03/08/09/13/14. Modelo, scanner, cliente, estados, parser, almacenamiento y UI son base a evolucionar, no trabajo nuevo por reimplementar.
- Licencia/avisos: no se asigna licencia nueva ni se deduce procedencia histórica por similitud. La ausencia de licencia raíz no demuestra permiso para relicenciar aportaciones ajenas.
- Dependencias: Android/Compose/coroutines, security-crypto y Bouncy Castle ya declaradas. Auditoría general de todas las dependencias de la aplicación fuera de alcance; artefactos exactos y distribución posterior en UNC-05.
- Uso/incorporación/distribución: conservar no introduce código externo; adaptaciones posteriores requieren procedencia y condiciones. No hay conclusión global de redistribución.
- Recomendación: **conservar código local**, corrigiendo diferencias acordadas en features posteriores. Motivo: separación de responsabilidades sin necesidad de arquitectura Java/JNI.
- Pendientes: [uncertainties.md](uncertainties.md), aceptación y recepción todavía no acreditadas.

## REU-06

- Alcance/origen: integración nativa/cargador y cabeceras, [SRC-08](sources.md#src-08), [SRC-10](sources.md#src-10), [SRC-11](sources.md#src-11), [SRC-13](sources.md#src-13), [SRC-21](sources.md#src-21).
- Licencia/avisos: módulo propio del programa, headers ec.h/opensslv.h con avisos OpenSSL propios. cryptopen.cpp no tiene declaración individual que resuelva todas sus dependencias. La macro de versión no acredita biblioteca efectiva ni licencia de un binario concreto.
- Dependencias: cargador, rutas/namespaces Android, libcrypto/libssl y archivos comunes. No se resuelve compatibilidad de la combinación ni se presupone excepción de biblioteca de sistema. No se descargan binarios de APK.
- Uso/incorporación/distribución: si se elige esta vía, inventariar binario efectivo y condiciones, preservando avisos específicos; GPL raíz no los sustituye.
- Recomendación: **investigar** solo si se necesitase; no incorporarlo en la vía Kotlin preferida. Motivo: complejidad/dependencias innecesarias para conservar arquitectura.
- Pendiente: [UNC-05](uncertainties.md#unc-05), que bloquea afirmar compatibilidad/distribución del cargador, no documentar el protocolo.

## Resultado

Seis candidatos revisados: tres adaptaciones condicionadas (REU-01/02/04), una conservación (REU-05) y dos investigaciones (REU-03/06). Ninguno autoriza copia automática. La revisión ha identificado avisos y dependencias relevantes para estas propuestas; los derechos/materiales no acreditados quedan como decisiones bloqueadas, sin afirmar compatibilidad global.
