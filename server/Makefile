JAR := target/server-0.1.0.jar

.PHONY: all run repl build start clean

all: build

# Compile et lance le programme
run:
	mvn -q compile exec:java

# Ouvre le terminal SQL
repl:
	mvn -q compile exec:java -Dexec.args="repl"

# Génère le .jar exécutable
build:
	mvn -q package

# Lance le .jar (le génère d'abord si besoin)
start: build
	java -jar $(JAR)

# Supprime les fichiers compilés
clean:
	mvn -q clean
