# Отчёт по лабораторным работам №7, №8 и №9

Индивидуальный вариант №6 — Университет.

## Лабораторная работа №7. Управление конфигурацией

### Реализованные требования

- Созданы внешние файлы `config/dev.properties` и `config/test.properties`.
- В конфигурации заданы параметры `max.students.per.group` и `max.disciplines.per.student`.
- В `dev` установлены небольшие лимиты `3` и `2`, в `test` — `5` и `4`.
- Добавлен класс `ApplicationConfig`.
- Конфигурация загружается из внешнего файла через `java.util.Properties`.
- Проверяются обязательные параметры, числовые значения, нулевые и отрицательные лимиты, отсутствующий файл.
- Ошибки конфигурации обрабатываются через `ConfigurationException` и логируются уровнем ERROR.
- Настройки передаются в `EnrollmentService` и `UniversityService` через конструкторы.
- JAR можно запускать с разными конфигурациями без повторной сборки.
- Выбор окружения `dev/test` добавлен в Jenkins Pipeline параметром `APP_ENV`.
- Тестовый ключ доступа к изменению записи читается из Jenkins Credentials и переменной `ENROLLMENT_ACCESS_KEY`.
- Секрет не записан в исходный код, Git, логи и Jenkinsfile.

### Как проверить

```powershell
java -jar target\lab1-1.0-SNAPSHOT.jar --config config\dev.properties --mode startup-check
java -jar target\lab1-1.0-SNAPSHOT.jar --config config\test.properties --mode startup-check
java -jar target\lab1-1.0-SNAPSHOT.jar --config config\missing.properties --mode startup-check
mvn -Dtest=university.config.ApplicationConfigTest test
```

Ожидаемый результат: `dev` печатает лимиты 3 и 2, `test` печатает лимиты 5 и 4. Для отсутствующего файла приложение завершается с кодом 2.

Дополнительно можно запустить один и тот же JAR в режиме `demo`: при `dev` третья дисциплина отклоняется, при `test` третья запись проходит.

## Лабораторная работа №8. Автоматизированное развертывание

### Реализованные требования

- Maven собирает исполняемый JAR с зависимостями через `maven-shade-plugin`.
- В `pom.xml` указан главный класс `university.Main`.
- Каталог развертывания: `C:\UniversityDeployment`.
- В Jenkinsfile добавлены этапы Deploy и Run and Verify.
- JAR копируется в `C:\UniversityDeployment\application.jar`.
- Конфигурации `dev` и `test` копируются в `C:\UniversityDeployment\config`.
- Предыдущий JAR сохраняется в `backup\previous-application.jar`.
- Приложение запускается с выбранным окружением.
- Проверяются успешный старт, запись студентов, лимит группы и лимит дисциплин.
- При ошибке запуска или проверки восстанавливается предыдущий JAR.
- Развертывание выполняется только после успешных Build, Static Analysis, Test и Reliability Testing.

### Как проверить

1. Выполнить Pipeline в Jenkins после появления актуального Jenkinsfile в GitHub.
2. Убедиться, что появился каталог `C:\UniversityDeployment`.
3. Повторно выполнить Pipeline и проверить появление `backup\previous-application.jar`.
4. Для проверки rollback временно сломать verify и убедиться, что предыдущий JAR восстановлен.

Локальная имитация:

```powershell
mvn package
powershell -File scripts\deploy-local.ps1
$env:ENROLLMENT_ACCESS_KEY = "<тестовый ключ>"
cd C:\UniversityDeployment
java -jar application.jar --config config\dev.properties --mode verify
powershell -File C:\Users\lenov\IdeaProjects\lab1\scripts\rollback-local.ps1
```

## Лабораторная работа №9. Надежность и обработка сбоев

### Реализованные требования

Проверяются ситуации:

1. Превышение максимального количества студентов в группе.
2. Повторная запись одного студента на одну дисциплину.
3. Превышение максимального количества дисциплин на одного студента.
4. Запись и создание сущностей с некорректными параметрами.
5. Запись при отсутствии свободных мест.
6. Некорректная конфигурация с нулевым или отрицательным лимитом.
7. Отсутствующий конфигурационный файл.
8. Запись с неверным ключом доступа.

Добавлены граничные тесты:

- отрицательный лимит;
- нулевой лимит;
- запись при достижении допустимого лимита;
- запись при превышении лимита;
- повторная запись на одну дисциплину.

Неудачная операция не изменяет количество студентов в группе и не создаёт новую запись.

Ожидаемые ошибки обрабатываются без аварийного завершения бизнес-операции. Используются уровни INFO, WARN и ERROR.

Метрики успешных и неуспешных операций публикуются в Prometheus-формате. Dashboard Grafana содержит панели общего числа операций, успешных и неуспешных операций, ошибок и причин отказов.

Если reliability-тесты завершаются ошибкой, Jenkins Pipeline останавливается и не переходит к Deploy.

### Как проверить

```powershell
mvn -Dtest=university.reliability.UniversityReliabilityTest,university.config.ApplicationConfigTest test
```

После отказа в логе должны быть сообщения WARN или ERROR, а размер коллекции записей должен остаться прежним.

Метрики:

```powershell
java -jar target\lab1-1.0-SNAPSHOT.jar --config config\dev.properties --mode server
Invoke-WebRequest http://127.0.0.1:9091/metrics
```

Prometheus: http://localhost:9090  
Grafana: http://localhost:3000/d/university-enrollment/university-enrollment

## Выполненные проверки

Локально выполнены:

- `mvn clean test` — 20 тестов, 0 ошибок и 0 падений
- `mvn checkstyle:check` — 0 нарушений
- `mvn package` — сборка успешна
- запуск JAR с `dev.properties` и `test.properties`
- режим `verify` для обеих конфигураций
- отсутствующий и некорректный конфигурационный файл
- ограничения записи студентов на дисциплины
- негативные сценарии и неизменность состояния после отказа
- HTTP endpoint и метрики
- скрипты `deploy-local.ps1` и `rollback-local.ps1`
- доступность Jenkins, Prometheus и Grafana

Jenkins Pipeline с новым Jenkinsfile на момент подготовки отчёта не запускался: актуальные файлы ещё не отправлены в GitHub, а задача `Lab3` читает Jenkinsfile из ветки `main`. Credential `university-enrollment-key` в Jenkins на момент проверки отсутствовал.

## Что остаётся выполнить вручную

1. Создать Jenkins credential типа Secret text с ID `university-enrollment-key`.
2. После отдельного разрешения выполнить commit и push.
3. Запустить Jenkins Pipeline с параметром `APP_ENV`.
4. На защите показать backup, rollback, Prometheus и Grafana.
