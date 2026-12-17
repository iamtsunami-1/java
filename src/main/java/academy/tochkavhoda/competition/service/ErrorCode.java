package academy.tochkavhoda.competition.service;

enum ErrorCode {
    OBJECT_REQUIRED("Требуется JSON-объект"),
    EXTRA_DATA("После JSON-объекта есть лишние данные"),
    INVALID_JSON("Некорректный JSON или тип поля"),
    INVALID_TEXT("Поле %s должно содержать от 1 до %d символов"),
    INVALID_LOGIN("Логин должен содержать от 3 до 40 латинских букв, цифр или знаков ._-"),
    INVALID_PASSWORD("Пароль должен содержать от 8 до 128 символов"),
    MISSING_DIRECTIONS("Укажите хотя бы одно направление"),
    LOGIN_TAKEN("Логин уже занят"),
    COMPANY_REGISTERED("Фирма уже зарегистрирована"),
    EXPERT_REGISTERED("Эксперт уже зарегистрирован"),
    INVALID_CREDENTIALS("Неверный логин или пароль"),
    INVALID_SESSION("Сессия недействительна. Войдите в систему"),
    EXPERT_REQUIRED("Операция доступна только эксперту"),
    PARTICIPANT_REQUIRED("Операция доступна только участнику"),
    EMPTY_BATCH("Добавьте хотя бы одну заявку"),
    INVALID_APPLICATION("Заявка должна быть JSON-объектом"),
    INVALID_AMOUNT("Сумма должна быть положительной, до 15 цифр до запятой и до 2 после"),
    INVALID_APPLICATION_ID("Некорректный идентификатор заявки"),
    APPLICATION_NOT_FOUND("Заявка не найдена"),
    NOT_OWNER("Отменить заявку может только её автор"),
    INVALID_FILTER("В фильтре указано направление вне специализации эксперта"),
    OUTSIDE_EXPERTISE("Заявка вне специализации эксперта"),
    INVALID_SCORE("Оценка должна быть целым числом от 1 до 5"),
    RATING_NOT_FOUND("У эксперта нет оценки этой заявки"),
    CONTEST_RUNNING("Конкурс ещё не завершён"),
    CONTEST_CLOSED("Конкурс завершён");

    private final String message;

    ErrorCode(String message) {
        this.message = message;
    }

    String describe(Object... arguments) {
        return message.formatted(arguments);
    }
}
