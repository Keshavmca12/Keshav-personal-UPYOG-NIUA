#!/usr/bin/env bash
set -euo pipefail
export JAVA_HOME="${JAVA_HOME:-/usr/lib/jvm/java-17-openjdk-amd64}"
export PATH="$JAVA_HOME/bin:$PATH"
cd "$(dirname "$0")/.."
mvn -q compile
CP=$(mvn -q dependency:build-classpath -Dmdep.includeScope=test -Dmdep.outputFile=/dev/stdout)
rm -rf target/test-classes/org/egov
mapfile -t SOURCES < <(
  {
    find src/test/java/org/egov/user/persistence/repository -name '*UnitTest.java'
    find src/test/java/org/egov/user/repository/builder -name '*QueryBuilderTest.java'
    find src/test/java/org/egov/user/repository/rowmapper -name '*Test.java'
  } | sort -u
)
javac -proc:none -cp "target/classes:$CP" -d target/test-classes "${SOURCES[@]}"
JACOCO_AGENT="${HOME}/.m2/repository/org/jacoco/org.jacoco.agent/0.8.11/org.jacoco.agent-0.8.11-runtime.jar"
mvn surefire:test -Dmaven.compiler.skip=true \
  -Dsurefire.includes='**/*UnitTest.java,**/*QueryBuilderTest.java,**/*RowMapper*Test.java' \
  -Dsurefire.failIfNoSpecifiedTests=false \
  "-DargLine=-javaagent:${JACOCO_AGENT}=destfile=target/jacoco.exec"
mvn -q jacoco:report -Dmaven.compiler.skip=true