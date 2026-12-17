#!/usr/bin/env bash
set -euo pipefail
export JAVA_HOME="${JAVA_HOME:-/usr/lib/jvm/java-17-openjdk-amd64}"
export PATH="$JAVA_HOME/bin:$PATH"
cd "$(dirname "$0")/.."
mvn -q compile
CP=$(mvn -q dependency:build-classpath -Dmdep.includeScope=test -Dmdep.outputFile=/dev/stdout)
rm -rf target/test-classes/org/egov
SOURCES=(
  src/test/java/org/egov/user/persistence/repository/*UnitTest.java
  src/test/java/org/egov/user/repository/builder/*QueryBuilderTest.java
  src/test/java/org/egov/user/repository/rowmapper/RowMapperUnitTest.java
)
javac -proc:none -cp "target/classes:$CP" -d target/test-classes "${SOURCES[@]}"
JACOCO_AGENT="${HOME}/.m2/repository/org/jacoco/org.jacoco.agent/0.8.11/org.jacoco.agent-0.8.11-runtime.jar"
mvn surefire:test -Dmaven.compiler.skip=true \
  -Dsurefire.includes='**/*UnitTest.java,**/*QueryBuilderTest.java,**/RowMapperUnitTest.java' \
  -Dsurefire.failIfNoSpecifiedTests=false \
  "-DargLine=-javaagent:${JACOCO_AGENT}=destfile=target/jacoco-persistence.exec"
mvn -q jacoco:report -Dmaven.compiler.skip=true -Djacoco.dataFile=target/jacoco-persistence.exec