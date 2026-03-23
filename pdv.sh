#!/bin/bash
# PDV - Script de inicialização
# Coloque este arquivo na mesma pasta que pdv.jar e a pasta libs/

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
JAR="$SCRIPT_DIR/pdv.jar"
LIBS="$SCRIPT_DIR/libs"

if [ ! -f "$JAR" ]; then
    echo "Erro: pdv.jar não encontrado em $SCRIPT_DIR"
    exit 1
fi

# Monta classpath com todas as libs
CP="$JAR"
for lib in "$LIBS"/*.jar; do
    CP="$CP:$lib"
done

# Detecta módulos JavaFX disponíveis no classpath
JAVAFX_MODS=""
for mod in javafx-controls javafx-fxml javafx-graphics javafx-base; do
    if ls "$LIBS"/${mod}*.jar 2>/dev/null | grep -q linux; then
        JAVAFX_MODS="$JAVAFX_MODS:$(ls "$LIBS"/${mod}*linux*.jar 2>/dev/null | head -1)"
    fi
done

java \
  --module-path "$LIBS" \
  --add-modules javafx.controls,javafx.fxml,javafx.graphics \
  -Dprism.order=sw \
  -Dfile.encoding=UTF-8 \
  -cp "$CP" \
  br.com.pdv.application.PDVApplication "$@"
