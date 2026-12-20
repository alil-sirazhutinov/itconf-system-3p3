# Конфликт в README.md

В ветках develop и feature/docs в одно и то же место добавили разные строки о статусе проекта

- develop — проверка ещё идёт
- feature/docs — версия 1.0 проверена

При выполнении `git merge develop` в ветке feature/docs Git показал CONFLICT. В выводе `git status --short` у README.md появилась отметка UU.

К тому времени тесты уже прошли, поэтому оставили строку «Статус проекта — версия 1.0 проверена». Удалили второй вариант и метки конфликта, затем выполнили `git add README.md` и `git commit`.

[Коммит с решением de1d0e0](https://github.com/alil-sirazhutinov/itconf-system-3p3/commit/de1d0e0)

Посмотреть оба варианта можно через `git show --remerge-diff de1d0e0`
