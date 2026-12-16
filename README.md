# Vuelta Manzana

Aplicación Android en **Kotlin + Jetpack Compose (Material 3)** orientada al **comercio local y servicios de barrio** en **Buenos Aires (ARS)** y **Madrid (EUR)**.

## Funcionalidades principales

- **Directorio comunitario en tiempo real (`/shops`)**: comercios locales (almacenes, panaderías, verdulerías, ferreterías) junto a fletes y oficios, compartidos en vivo entre todos los vecinos mediante **Firebase Firestore** con reglas de seguridad y acceso con **Google Sign-In (Credential Manager)**.
- **Ofertas de hoy en la manzana + Photo Picker**: carrusel de promociones diarias, catálogo de hasta 5 productos destacados y vista previa de foto de vidriera usando el selector de fotos de Android sin permisos amplios de almacenamiento.
- **Pedidos directos por WhatsApp**: botón directo desde la ficha del comercio y el cotizador con mensaje precargado del pedido o presupuesto.
- **Reseñas vecinales (`/reviews`)**: calificaciones de 1 a 5 estrellas, etiquetas rápidas de recomendación e insignia *"Recomendado en la cuadra"* con promedio en vivo.
- **Modo Comercio y Kit QR de mostrador**: alta rápida en 3 pasos, reclamo de fichas de Datos Abiertos, horarios de atención, cupón de primera compra y cartel QR listo para compartir.
- **Asistente barrial inteligente y mapa interactivo**: búsqueda en lenguaje natural con **Firebase AI Logic**, mapa georreferenciado con zoom/paneo y cotizador dinámico punto a punto con factores en tiempo real.

## Requisitos y compilación

- **Android Studio** (AGP + Kotlin DSL, `compileSdk 36`, `minSdk 24`, Java 11).
- Proyecto **Firebase** configurado con Firestore, Authentication (Google Sign-In) y App Check / AI Logic.
- Compilación local:

```bash
./gradlew :app:assembleDebug
```
