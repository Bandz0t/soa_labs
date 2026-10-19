# XML-�������

`examples/<SchemaName>.xml` �������� ������ XML-������ ������� ���������� OpenAPI.
��� �� ����� �������� � ���������� `x-xml-example` ��������������� �����.
���� �������� � ������� ������������� ����� ����������� OpenAPI `example`/`examples`
�� ������ `application/xml`, ����� Swagger UI ��������� ������� XML.

�������������� nullable-���� ���������� ����������� XML-��������; ������ �������
�� ������������ null ��� �������� ����� � ��������. `MusicBandInput` �� ��������
��������� `id` � `creationDate`. ��������� � ���������� ����������
`<musicBands><page>�</page><size>�</size><totalPages>�</totalPages><totalElements>�</totalElements><items><musicBand>�</musicBand></items></musicBands>`.
���������� ����� ���������� `<musicBands><musicBand>�</musicBand></musicBands>`,
���������� ��������� � `<frontMen><person>�</person></frontMen>`.

�������� �� ����� ����������� (Python 3.10+):

```sh
python -m pip install -r scripts/requirements-validation.txt
python scripts/validate_openapi.py
```

��������� ��������� OpenAPI 3.0.3, ��� ��������� ������, ������������ ��������,
XML-����� � ��������� ��������, ������������ �������� ������ (������� date-time,
readOnly � required), XML-���� ������ � ��������� ����������� ���������� �������.
�� ����� ��������� ���������� ������ �������� � `x-xml-example` � ������� XML-��������
��� ������� ���� ������� � ������. �������� DELETE 204 ����������� ��������: ���� ���.

����������� �������� � ������������. ���������� HTTP-�������� � ������������ �1 �� ������.
