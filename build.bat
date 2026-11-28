@echo off
echo ========================================
echo Сборка BladeProtect с DataManager
echo ========================================

REM Очистка предыдущей сборки
if exist build (
    echo Очистка предыдущей сборки...
    rmdir /s /q build
)

REM Сборка проекта
echo Сборка проекта...
gradlew.bat build

if %errorlevel% equ 0 (
    echo.
    echo ========================================
    echo Сборка завершена успешно!
    echo ========================================
    echo JAR файл находится в: build/libs/BladeProtect-1.0-SNAPSHOT.jar
    
    if exist "build/libs/BladeProtect-1.0-SNAPSHOT.jar" (
        copy "build/libs/BladeProtect-1.0-SNAPSHOT.jar" "BladeProtect.jar"
        echo BladeProtect.jar создан в корневой папке
    )
    
    echo.
    echo ВАЖНО: Убедитесь, что DataManager установлен на сервере!
    echo Скачайте DataManager с: https://cloudburstmc.org/resources/datamanager.892/
) else (
    echo.
    echo ========================================
    echo Ошибка при сборке!
    echo ========================================
    echo Проверьте, что у вас установлен Java и Gradle
)

echo.
pause 