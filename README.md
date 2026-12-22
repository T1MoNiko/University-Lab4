# Университет: запись студентов на дисциплины

## Назначение приложения

Приложение управляет записью студентов на учебные дисциплины. Это учебный Java-проект для лабораторных работ №7, №8 и №9 по дисциплине «Инструментальные средства поддержки разработки программного обеспечения».

## Индивидуальный вариант №6

Вариант №6 — **Университет**.

Реализованная бизнес-логика:

1. Создание студентов.
2. Создание учебных групп.
3. Создание учебных дисциплин.
4. Запись студента на дисциплину.
5. Проверка количества студентов в группе.
6. Проверка максимального количества дисциплин на одного студента.
7. Запрет повторной записи одного студента на одну дисциплину.
8. Отказ при превышении ограничений.
9. Просмотр записей студентов.
10. Получение количества свободных мест в группе.

Ограничения задаются внешней конфигурацией и влияют на работу приложения без повторной сборки JAR:

- `max.students.per.group` — максимальное число студентов в учебной группе и максимальное число студентов на дисциплине;
- `max.disciplines.per.student` — максимальное число дисциплин на одного студента.

При отказе состояние группы и список записей не изменяются.

## Что реализовано в лабораторных работах

### Лабораторная работа №7. Управление конфигурацией

- Внешние файлы `config/dev.properties` и `config/test.properties`.
- В `dev` лимиты `3` и `2`, в `test` — `5` и `4`.
- Класс `ApplicationConfig` загружает параметры через `java.util.Properties`.
- Проверяются отсутствующий файл, пропущенные параметры, нечисловые, нулевые и отрицательные значения.
- Один и тот же JAR запускается с разными конфигурациями.
- В Jenkins Pipeline предусмотрен параметр `APP_ENV`.
- Ключ доступа читается из Jenkins Credentials и переменной `ENROLLMENT_ACCESS_KEY`.
- Секрет не хранится в исходном коде, Git, логах и Jenkinsfile.

### Лабораторная работа №8. Автоматизированное развертывание

- Maven собирает исполняемый JAR.
- Jenkins Pipeline содержит этапы Checkout, Build, Static Analysis, Test, Reliability Testing, Package, Deploy, Run and Verify.
- JAR и конфигурации копируются в `C:\UniversityDeployment`.
- Перед заменой текущий JAR сохраняется в `backup\previous-application.jar`.
- Если Run and Verify завершается ошибкой, предыдущий JAR восстанавливается.
- Развертывание выполняется только после успешных сборки, Checkstyle и тестов.

### Лабораторная работа №9. Надежность и обработка сбоев

- Негативные JUnit-тесты проверяют переполнение группы, повторную запись, лимит дисциплин, некорректные параметры и ошибочный ключ доступа.
- Есть граничные проверки: запись на допустимом лимите и отказ при превышении.
- После неуспешной операции состояние системы не меняется.
- Ошибки логируются уровнями INFO, WARN и ERROR.
- Метрики доступны по адресу `http://127.0.0.1:9091/metrics`.
- Prometheus собирает метрики приложения, Grafana показывает dashboard `University Enrollment`.
- Если reliability-тесты падают, Pipeline останавливается до Deploy.

## Структура проекта

```
lab1/
  config/
    dev.properties
    test.properties
  monitoring/
    prometheus.yml
    prometheus-native.yml
    grafana/
  scripts/
    deploy-local.ps1
    rollback-local.ps1
  src/main/java/university/
    config/ApplicationConfig.java
    model/
    repository/
    security/EnrollmentAccess.java
    service/
    monitoring/
    Main.java
  src/test/java/university/
  Jenkinsfile
  pom.xml
  docker-compose.yml
  README.md
  REPORT.md
```

Каталог развертывания находится вне проекта и вне workspace Jenkins:

```
C:\UniversityDeployment\
  application.jar
  config\
    dev.properties
    test.properties
  backup\
    previous-application.jar
```

## Используемые технологии

- Java 21
- Maven
- JUnit 5
- SLF4J и Logback
- Micrometer Prometheus Registry
- Checkstyle
- Jenkins Pipeline
- Prometheus
- Grafana
- Docker Compose (опционально)

Приложение не использует Spring Boot. Метрики доступны по адресу `http://127.0.0.1:9091/metrics`.

## Запуск проекта

Требуются JDK 21 и Maven.

```powershell
cd C:\Users\lenov\IdeaProjects\lab1
mvn clean package
```

Для операций изменения записи нужен ключ доступа в переменной окружения `ENROLLMENT_ACCESS_KEY`. Ключ не хранится в исходном коде.

```powershell
$env:ENROLLMENT_ACCESS_KEY = "<ключ из Jenkins Credentials или локальный тестовый ключ>"
```

## Проверка конфигураций dev и test

В `config/dev.properties`:

```
max.students.per.group=3
max.disciplines.per.student=2
```

В `config/test.properties`:

```
max.students.per.group=5
max.disciplines.per.student=4
```

Запуск без повторной сборки JAR:

```powershell
java -jar target\lab1-1.0-SNAPSHOT.jar --env dev --config-dir config --mode startup-check
java -jar target\lab1-1.0-SNAPSHOT.jar --env test --config-dir config --mode startup-check
```

или

```powershell
java -jar target\lab1-1.0-SNAPSHOT.jar --config config\dev.properties --mode demo
java -jar target\lab1-1.0-SNAPSHOT.jar --config config\test.properties --mode demo
```

Ожидаемый результат: `dev` печатает лимиты 3 и 2, `test` печатает лимиты 5 и 4. В режиме `demo` с `dev` третья дисциплина отклоняется, с `test` третья запись проходит.

Проверка ошибочной конфигурации:

```powershell
java -jar target\lab1-1.0-SNAPSHOT.jar --config config\missing.properties --mode startup-check
```

Ожидаемый результат: код завершения 2 и сообщение об ошибке конфигурации.

Сервер метрик:

```powershell
java -jar target\lab1-1.0-SNAPSHOT.jar --config config\dev.properties --mode server
```

Проверка ограничений:

```powershell
java -jar target\lab1-1.0-SNAPSHOT.jar --config config\dev.properties --mode verify
```

Проверка старта:

```powershell
java -jar target\lab1-1.0-SNAPSHOT.jar --config config\dev.properties --mode startup-check
```

## Выполнение тестов

```powershell
mvn clean test
mvn checkstyle:check
mvn package
```

Негативные и граничные проверки находятся в классах:

- `university.service.EnrollmentServiceTest`
- `university.config.ApplicationConfigTest`
- `university.reliability.UniversityReliabilityTest`

Отдельно reliability-тесты:

```powershell
mvn "-Dtest=university.reliability.UniversityReliabilityTest,university.config.ApplicationConfigTest" test
```

## Запуск Jenkins Pipeline

1. Запустите Jenkins: `java -jar C:\Users\lenov\Downloads\jenkins.war --httpPort=8080`
2. Откройте http://localhost:8080
3. Создайте credential типа Secret text с ID `university-enrollment-key`. Значение ключа задаётся только в Jenkins Credentials.
4. Убедитесь, что задача `Lab3` читает Jenkinsfile из репозитория и что актуальный Jenkinsfile уже находится в ветке `main`.
5. Откройте задачу `Lab3`.
6. Запустите сборку через **Build with Parameters** и выберите `APP_ENV=dev` или `APP_ENV=test`.

Этапы Pipeline:

1. Checkout
2. Build
3. Static Analysis
4. Test
5. Reliability Testing
6. Package
7. Deploy
8. Run and Verify

Если сборка, Checkstyle, обычные тесты или reliability-тесты завершаются ошибкой, этапы Deploy и Run and Verify не выполняются.

Пока изменения лабораторных №7–№9 не отправлены в GitHub, Jenkins продолжает выполнять старый Jenkinsfile из ветки `main`. Для запуска нового Pipeline нужен commit и push.

## Развертывание

Этап Deploy:

- создаёт `C:\UniversityDeployment`;
- сохраняет текущий JAR в `backup\previous-application.jar`;
- копирует новый JAR как `application.jar`;
- копирует `config\dev.properties` и `config\test.properties`.

Локально:

```powershell
mvn package
powershell -File scripts\deploy-local.ps1
```

## Backup и Rollback

Перед заменой JAR текущая версия копируется в `C:\UniversityDeployment\backup\previous-application.jar`.

Если этап Run and Verify завершается ошибкой, Jenkins восстанавливает предыдущий JAR.

Локальная проверка backup:

```powershell
powershell -File scripts\deploy-local.ps1
Get-ChildItem C:\UniversityDeployment\backup
```

Локальная проверка rollback:

```powershell
powershell -File scripts\rollback-local.ps1
```

Для демонстрации на защите можно повторно выполнить deploy, убедиться в появлении backup, затем выполнить rollback и снова запустить `application.jar` из каталога развертывания.

## Запуск Prometheus

Локально уже есть Prometheus:

```
C:\Users\lenov\Downloads\prometheus-3.16.0.windows-amd64\prometheus-3.16.0.windows-amd64\prometheus.exe
```

Сначала запустите приложение в режиме `server`, затем:

```powershell
cd C:\Users\lenov\Downloads\prometheus-3.16.0.windows-amd64\prometheus-3.16.0.windows-amd64
.\prometheus.exe --config.file=C:\Users\lenov\IdeaProjects\lab1\monitoring\prometheus-native.yml
```

Интерфейс: http://localhost:9090

Проверка target: http://localhost:9090/targets  
Запрос метрики: `university_operations_total`

Через Docker Compose:

```powershell
docker compose up -d
```

## Запуск Grafana

Служба Windows Grafana может не стартовать без прав администратора, а база в `Program Files` может быть недоступна для записи. Надёжный локальный запуск:

```powershell
$data = 'C:\Users\lenov\grafana-university-data'
New-Item -ItemType Directory -Force -Path $data, "$data\log", "$data\provisioning\datasources", "$data\provisioning\dashboards" | Out-Null
Copy-Item monitoring\grafana\provisioning-native\datasources\prometheus.yml "$data\provisioning\datasources\prometheus.yml" -Force
Copy-Item monitoring\grafana\provisioning-native\dashboards\dashboards.yml "$data\provisioning\dashboards\dashboards.yml" -Force
```

Затем:

```powershell
& 'C:\Program Files\GrafanaLabs\grafana\bin\grafana.exe' server --homepath 'C:\Program Files\GrafanaLabs\grafana' --config 'C:\Program Files\GrafanaLabs\grafana\conf\defaults.ini' cfg:paths.data=C:\Users\lenov\grafana-university-data cfg:paths.logs=C:\Users\lenov\grafana-university-data\log 'cfg:paths.plugins=C:\Program Files\GrafanaLabs\grafana\data\plugins' cfg:paths.provisioning=C:\Users\lenov\grafana-university-data\provisioning
```

Интерфейс: http://localhost:3000

Логин и пароль новой локальной базы: `admin` / `admin`.

Dashboard: папка **University**, имя **University Enrollment**.  
Прямая ссылка: http://localhost:3000/d/university-enrollment/university-enrollment

При запуске через Docker Compose Grafana также доступна на http://localhost:3000.

## Проверка метрик

После запуска `--mode server`:

```powershell
Invoke-WebRequest http://127.0.0.1:9091/metrics
Invoke-WebRequest http://127.0.0.1:9091/health
```

Отслеживаемые показатели:

- общее количество операций;
- успешные операции;
- неуспешные операции;
- ошибки;
- отказы из-за переполнения группы;
- повторные записи;
- отказы из-за лимита дисциплин;
- ошибки конфигурации.

Чтобы панели Grafana заполнились, выполните несколько успешных и неуспешных операций через HTTP API сервера метрик или режим `verify`, затем обновите dashboard.

## Демонстрация индивидуальных требований

1. Запустите приложение с `dev` и покажите лимиты 3 и 2.
2. Создайте группу и добавьте трёх студентов.
3. Покажите, что свободных мест стало 0.
4. Попробуйте добавить четвёртого студента — операция отклоняется, число студентов не меняется.
5. Запишите студента на две дисциплины.
6. Третья запись отклоняется из-за лимита дисциплин.
7. Повторная запись на ту же дисциплину отклоняется.
8. Запустите приложение с `test` без пересборки JAR и покажите лимиты 5 и 4.
9. Покажите логи INFO/WARN/ERROR в `logs/application.log`.
10. Откройте `/metrics`, Prometheus и Grafana.
11. Покажите Jenkins Pipeline, backup и rollback.

## Что нужно выполнить вручную перед защитой

1. Создать в Jenkins credential `university-enrollment-key`, если его ещё нет.
2. После разрешения выполнить commit и push актуальных файлов, чтобы Jenkins взял новый Jenkinsfile.
3. Запустить Pipeline с `APP_ENV=dev` и `APP_ENV=test`.
4. При необходимости запустить приложение в режиме `server`, Prometheus и Grafana.
5. На защите показать смену конфигурации, отказ записи, backup и rollback.
