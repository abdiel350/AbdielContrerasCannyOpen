# Práctica — Detección de bordes Canny con OpenCV

Informe Técnico: Filtro Canny Multiplataforma (Android & iOS)
Asignatura: Desarrollo de Aplicaciones para Dispositivos Móviles / Visión Artificial
Alumno: Abdiel Contreras
Tecnologías: OpenCV 4.x, CameraX (Android), Swift/Objective-C++ (iOS)

# Descripción de la app a desarrollarse:
Esta práctica implementa el algoritmo de detección de bordes de Canny en tiempo real.
Se han desarrollado dos versiones nativas (Android e iOS) compartiendo la misma lógica de procesamiento mediante la librería OpenCV,
permitiendo al usuario ajustar la sensibilidad y calidad del filtro a través de controles interactivos.

# Requerimientos Técnicos Cumplidos
Entorno Android:

    IDE: Android Studio Narwhal (3 Feature Drop).

    Versión de Compilación: API Level 36 (Android 16 Baklava).

    Build System: Gradle 8.13. No se realizaron actualizaciones arbitrarias para garantizar la estabilidad del entorno según las instrucciones.

    Gestión de Dependencias: Se configuró OpenCV mediante implementación remota en Gradle, eliminando binarios innecesarios en la entrega final para reducir el peso del archivo ZIP.

Entorno iOS (Mac M4):

    IDE: Xcode 16.2.

    Lenguajes: Swift 6 y Objective-C++.

    Gestión de Librerías: Se utilizó Swift Package Manager (SPM) para la integración de OpenCV, manteniendo la entrega limpia de binarios externos.

# Implementación y Funcionalidades
Controles en Tiempo Real (Sliders):

La aplicación incluye tres controles deslizantes que afectan directamente al pipeline de visión artificial:

    Blur (Suavizado): Controla el radio del Kernel del filtro Gaussiano para reducir el ruido previo a la detección.

    Edge Threshold (Umbral): Define la sensibilidad del algoritmo de Canny mediante un sistema de histéresis (relación 1:3 entre umbral bajo y alto).

    Gradient Angle (Apertura Sobel): Ajusta el parámetro apertureSize (3, 5, 7) para el cálculo de los gradientes.

Optimizaciones de Alto Rendimiento:

Se ha implementado una solución profesional para el coloreado de los bordes

    Error evitado: Se descartó el procesamiento píxel a píxel mediante bucles manuales en Java/Swift por ser ineficiente y provocar ANR (Application Not Responding).

    Solución profesional: Se ha utilizado el método setTo de OpenCV con máscaras binarias. El filtro Canny genera la máscara, y la función nativa aplica el color verde de forma vectorizada en C++, incrementando los FPS de forma significativa.


# Problemas encontrados:

Incompatibilidad de Cámaras en Entornos Remotos:

    Problema: Al desarrollar en un Mac Mini M4 en la nube, el simulador de iOS no dispone de cámara física.

    Solución: Se implementó una lógica condicional. En la versión de iOS para entrega, el filtro se aplica sobre un recurso de imagen estática (Asset) para demostrar la funcionalidad técnica del algoritmo Canny y la interactividad de los sliders, garantizando la validación por parte del profesor.

 Conversión de Formatos (CameraX a OpenCV):

    Problema: El formato YUV_420_888 de CameraX no es legible directamente por los algoritmos de Canny.

    Solución: Se aisló el canal de luminancia (Y-Plane) para obtener directamente una matriz en escala de grises sin consumo extra de CPU en conversiones de color.

 Puente Tecnológico en iOS:

    Problema: Swift no puede ejecutar código OpenCV de forma nativa.

    Solución: Se desarrolló un Wrapper en Objective-C++ (.mm) que actúa como puente, permitiendo que la interfaz en SwiftUI se comunique con el motor de procesamiento en C++.

Se adjuntan vídeos demostrativos para cada plataforma donde se valida el uso dinámico de los sliders y el funcionamiento del botón Start/Stop.
https://mega.nz/file/iEd3lCxQ#d597sxpIl2dtpe1WhJoKFW0pc6bYAoVpzCA68r0SIk0
