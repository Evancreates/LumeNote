@ECHO OFF
SETLOCAL
SET APP_HOME=%~dp0

IF DEFINED JAVA_HOME (
  SET JAVA_EXE=%JAVA_HOME%\bin\java.exe
) ELSE (
  SET JAVA_EXE=java.exe
)

"%JAVA_EXE%" -version >NUL 2>&1
IF NOT %ERRORLEVEL% EQU 0 (
  ECHO ERROR: Java 17 or newer was not found. 1>&2
  ECHO Install Android Studio or set JAVA_HOME to a JDK 17 installation. 1>&2
  EXIT /B 1
)

"%JAVA_EXE%" -Dorg.gradle.appname=gradlew -classpath "%APP_HOME%gradle\wrapper\gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain %*
ENDLOCAL
