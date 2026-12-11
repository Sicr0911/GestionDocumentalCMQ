# Reglas de R8 para la version release (minify y shrinkResources activados).
#
# Gson arma los objetos leyendo los nombres de los campos por reflexion. Si R8 los renombra
# (por ejemplo "titulo" -> "a"), el JSON del backend deja de calzar y llegan campos vacios.
# Por eso se conservan tal cual las clases que viajan por la red: los DTO de data.network
# y los modelos/enums de data.model (Usuario, Rol, TipoDocumento, EstadoDocumento, etc.).
-keep class cl.duoc.cmqdocs.data.network.** { *; }
-keep class cl.duoc.cmqdocs.data.model.** { *; }

# Gson necesita las firmas genericas (List<DocumentoRemoto>) y las anotaciones.
-keepattributes Signature, *Annotation*, InnerClasses, EnclosingMethod

# Numeros de linea en los errores, para poder leer un stack trace de la version release.
-keepattributes SourceFile, LineNumberTable
-renamesourcefileattribute SourceFile
