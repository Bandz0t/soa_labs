#!/usr/bin/env python3
"""
Контрактные тесты лабораторной №2 по openapi/openapi.yaml.

Запуск (только стандартная библиотека):
  python3 tests/contract_test.py --musicband https://localhost:40917/api/v1 \
      --grammy https://localhost:41917/api/v1 \
      --http-redirect http://localhost:40918/api/v1/bands --http-redirect http://localhost:41918/api/v1/grammy/x

Сертификаты самоподписанные, поэтому проверка TLS отключена (--cafile включает её).
Тесты создают группы с префиксом имени ZzTest-<random> и удаляют их в конце.
"""
import argparse
import random
import ssl
import string
import sys
import urllib.error
import urllib.parse
import urllib.request
import xml.etree.ElementTree as ET

PASSED = 0
FAILED = []


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        return None


def make_opener(cafile):
    ctx = ssl.create_default_context(cafile=cafile) if cafile else ssl._create_unverified_context()
    return urllib.request.build_opener(urllib.request.HTTPSHandler(context=ctx), NoRedirect)


OPENER = None


def call(method, url, body=None, content_type="application/xml"):
    data = body.encode("utf-8") if isinstance(body, str) else body
    req = urllib.request.Request(url, data=data, method=method)
    req.add_header("Accept", "application/xml")
    if data is not None and content_type:
        req.add_header("Content-Type", content_type)
    try:
        with OPENER.open(req, timeout=20) as r:
            return r.status, dict(r.headers), r.read().decode("utf-8")
    except urllib.error.HTTPError as e:
        return e.code, dict(e.headers), e.read().decode("utf-8", "replace")


def xml(text):
    return ET.fromstring(text)


def check(name, cond, detail=""):
    global PASSED
    if cond:
        PASSED += 1
        print(f"  ok   {name}")
    else:
        FAILED.append(name)
        print(f"  FAIL {name} {detail}")


def check_error(name, resp, code):
    status, headers, body = resp
    ok = status == code
    try:
        root = xml(body)
        ok = ok and root.tag == "error" and root.findtext("code") == str(code) \
            and bool(root.findtext("message")) and bool(root.findtext("timestamp"))
    except ET.ParseError:
        ok = False
    check(name, ok, f"-> {status} {body[:300]!r}")


def band_xml(name, x=120, y=45.5, participants=None, genre=None, front=None):
    parts = [f"<musicBand><name>{name}</name><coordinates><x>{x}</x><y>{y}</y></coordinates>"]
    if participants is not None:
        parts.append(f"<numberOfParticipants>{participants}</numberOfParticipants>")
    if genre is not None:
        parts.append(f"<genre>{genre}</genre>")
    if front is not None:
        parts.append(front)
    parts.append("</musicBand>")
    return "".join(parts)


def person_xml(name, weight, loc=None):
    location = ""
    if loc:
        location = f"<location><x>{loc[0]}</x><y>{loc[1]}</y><name>{loc[2]}</name></location>"
    return f"<frontMan><name>{name}</name><weight>{weight}</weight>{location}</frontMan>"


def q(params):
    return urllib.parse.urlencode(params, doseq=True)


def test_musicband(base):
    print(f"MusicBand Service: {base}")
    tag = "ZzTest-" + "".join(random.choices(string.ascii_letters, k=6))
    created = []

    def create(body):
        s, h, b = call("POST", base + "/bands", body)
        if s == 201:
            created.append(int(xml(b).findtext("id")))
        return s, h, b

    # --- POST
    s, h, b = create(band_xml(f"{tag}-A", participants=5, genre="SOUL",
                              front=person_xml("Alex Rivers", 74, (59.93, 30, "Санкт-Петербург"))))
    check("POST 201", s == 201, f"-> {s} {b[:300]}")
    a = xml(b)
    a_id = int(a.findtext("id"))
    check("POST Location header", h.get("Location", "").endswith(f"/bands/{a_id}"), str(h.get("Location")))
    check("POST creationDate RFC3339 Z", a.findtext("creationDate", "").endswith("Z"), a.findtext("creationDate"))
    check("POST UTF-8 roundtrip", a.findtext("frontMan/location/name") == "Санкт-Петербург")
    s, h, b = create(band_xml(f"{tag}-B", x=-619, participants=1, genre="HIP_HOP", front=person_xml("Alex Rivers", 74)))
    b_id = int(xml(b).findtext("id")) if s == 201 else None
    check("POST minimal x=-619 ok", s == 201, f"-> {s} {b[:200]}")
    s, h, b = create(band_xml(f"{tag}-C"))
    c_id = int(xml(b).findtext("id")) if s == 201 else None
    check("POST without optional fields", s == 201 and xml(b).find("numberOfParticipants") is None, b[:200])
    s, h, b = create(band_xml(f"{tag}-D", participants=10, genre="SOUL", front=person_xml("Alex Rivers", 74, (59.93, 30, "Санкт-Петербург"))))
    check("POST D", s == 201)

    # --- POST errors
    check_error("POST malformed XML -> 400", call("POST", base + "/bands", "<musicBand><name>x</name>"), 400)
    check_error("POST empty body -> 400", call("POST", base + "/bands", ""), 400)
    check_error("POST x=abc -> 400", call("POST", base + "/bands", band_xml("t", x="abc")), 400)
    check_error("POST empty <numberOfParticipants/> -> 400",
                call("POST", base + "/bands", band_xml("t", participants="")), 400)
    check_error("POST bad genre -> 400", call("POST", base + "/bands", band_xml("t", genre="ROCK")), 400)
    check_error("POST unknown element -> 400",
                call("POST", base + "/bands", "<musicBand><name>t</name><coordinates><x>1</x><y>1</y></coordinates><foo>1</foo></musicBand>"), 400)
    check_error("POST x=-620 -> 422", call("POST", base + "/bands", band_xml("t", x=-620)), 422)
    check_error("POST participants=0 -> 422", call("POST", base + "/bands", band_xml("t", participants=0)), 422)
    check_error("POST empty name -> 422", call("POST", base + "/bands", band_xml("")), 422)
    check_error("POST no name -> 422",
                call("POST", base + "/bands", "<musicBand><coordinates><x>1</x><y>1</y></coordinates></musicBand>"), 422)
    check_error("POST no coordinates -> 422", call("POST", base + "/bands", "<musicBand><name>t</name></musicBand>"), 422)
    check_error("POST frontMan weight=0 -> 422",
                call("POST", base + "/bands", band_xml("t", front=person_xml("P", 0))), 422)
    check_error("POST location without name -> 422",
                call("POST", base + "/bands", band_xml("t", front="<frontMan><name>P</name><weight>1</weight><location><x>1</x><y>1</y></location></frontMan>")), 422)
    check_error("POST duplicate element -> 400",
                call("POST", base + "/bands", "<musicBand><name>a</name><name>b</name><coordinates><x>1</x><y>1</y></coordinates></musicBand>"), 400)
    check_error("POST wrong root -> 400",
                call("POST", base + "/bands", "<band><name>a</name><coordinates><x>1</x><y>1</y></coordinates></band>"), 400)
    check_error("POST empty <frontMan/> -> 400",
                call("POST", base + "/bands", band_xml("t", front="<frontMan/>")), 400)
    check_error("POST JSON content type -> 400", call("POST", base + "/bands", '{"name":"x"}', "application/json"), 400)

    # --- GET by id
    s, h, b = call("GET", f"{base}/bands/{a_id}")
    check("GET by id 200", s == 200 and xml(b).findtext("name") == f"{tag}-A", b[:200])
    check_error("GET /bands/abc -> 400", call("GET", base + "/bands/abc"), 400)
    check_error("GET /bands/0 -> 400", call("GET", base + "/bands/0"), 400)
    check_error("GET /bands/99999999999 -> 400", call("GET", base + "/bands/99999999999"), 400)
    check_error("GET /bands/2147483647 -> 404", call("GET", base + "/bands/2147483647"), 404)

    # --- PUT
    s, h, b = call("PUT", f"{base}/bands/{a_id}", band_xml(f"{tag}-A", participants=6))
    u = xml(b) if s == 200 else None
    check("PUT 200 full replace", s == 200 and u.findtext("numberOfParticipants") == "6"
          and u.find("genre") is None and u.find("frontMan") is None, b[:300])
    check("PUT keeps creationDate", u is not None and u.findtext("creationDate") == a.findtext("creationDate"))
    check_error("PUT missing -> 404", call("PUT", base + "/bands/2147483647", band_xml("t")), 404)
    check_error("PUT invalid -> 422", call("PUT", f"{base}/bands/{a_id}", band_xml("t", participants=0)), 422)
    check_error("PUT bad id -> 400", call("PUT", base + "/bands/-1", band_xml("t")), 400)
    call("PUT", f"{base}/bands/{a_id}", band_xml(f"{tag}-A", participants=5, genre="SOUL",
                                                  front=person_xml("Alex Rivers", 74, (59.93, 30, "Санкт-Петербург"))))

    # --- GET /bands: filters, sort, pagination
    s, h, b = call("GET", f"{base}/bands?" + q({"filter[name]": f"{tag}-A"}))
    r = xml(b)
    check("GET list filter[name]", s == 200 and r.findtext("totalElements") == "1"
          and r.find("items/musicBand") is not None, b[:300])
    s, h, b = call("GET", f"{base}/bands?filter[genre]=SOUL&filter[numberOfParticipants][gte]=5&size=100")
    names = [m.findtext("name") for m in xml(b).iter("musicBand")]
    check("GET list raw brackets, genre+gte", s == 200 and f"{tag}-A" in names and f"{tag}-D" in names
          and f"{tag}-B" not in names, b[:300])
    s, h, b = call("GET", f"{base}/bands?" + q({"filter[frontMan.location.name]": "Санкт-Петербург", "size": 100}))
    check("GET list nested filter UTF-8", s == 200 and f"{tag}-A" in [m.findtext("name") for m in xml(b).iter("musicBand")], b[:200])
    s, h, b = call("GET", f"{base}/bands?" + q({"filter[name]": f"{tag}-C", "filter[genre]": "SOUL"}))
    check("GET list null field does not match", s == 200 and xml(b).findtext("totalElements") == "0", b[:200])
    ids = sorted(created)
    s, h, b = call("GET", f"{base}/bands?" + q({"filter[name]": f"{tag}-A"}) + f"&filter[id]={a_id}")
    check("GET list filter[id]", s == 200 and xml(b).findtext("totalElements") == "1")

    # sort by numberOfParticipants with nulls last in both directions, restricted to our test bands
    for direction, expected in (("asc", [b_id, a_id, None, c_id]), ("desc", [None, a_id, b_id, c_id])):
        s, h, b = call("GET", f"{base}/bands?" + q({"sort": [f"numberOfParticipants,{direction}"], "size": 100,
                                                     "filter[coordinates.y]": "45.5"}))
        got = [int(m.findtext("id")) for m in xml(b).iter("musicBand") if m.findtext("name", "").startswith(tag)]
        exp = [i for i in expected if i is not None]
        if direction == "desc":
            exp = [ids[-1], a_id, b_id, c_id]  # D(10) > A(5) > B(1) > C(null)
        else:
            exp = [b_id, a_id, ids[-1], c_id]  # B(1) < A(5) < D(10) < C(null)
        check(f"GET sort numberOfParticipants,{direction} nulls last", got == exp, f"got {got} expected {exp}")
    s, h, b = call("GET", f"{base}/bands?sort=frontMan.name,asc&sort=coordinates.x,desc&size=100")
    check("GET multi-sort 200", s == 200)
    s, h, b = call("GET", f"{base}/bands?" + q({"filter[frontMan.name]": "Alex Rivers", "sort": "frontMan.name,asc", "size": 1, "page": 2}))
    r = xml(b)
    check("GET pagination meta", s == 200 and r.findtext("page") == "2" and r.findtext("size") == "1"
          and int(r.findtext("totalElements")) >= 3 and r.findtext("totalPages") == r.findtext("totalElements")
          and len(list(r.iter("musicBand"))) == 1, b[:300])
    s, h, b = call("GET", f"{base}/bands?" + q({"filter[name]": f"{tag}-A", "page": 5}))
    r = xml(b)
    check("GET page beyond end -> 200 empty items", s == 200 and r.find("items") is not None
          and len(list(r.iter("musicBand"))) == 0 and r.findtext("totalElements") == "1", b[:300])
    s, h, b = call("GET", f"{base}/bands")
    r = xml(b)
    check("GET defaults page=1 size=10", r.findtext("page") == "1" and r.findtext("size") == "10")
    check_error("GET size=0 -> 400", call("GET", base + "/bands?size=0"), 400)
    check_error("GET size=101 -> 400", call("GET", base + "/bands?size=101"), 400)
    check_error("GET page=0 -> 400", call("GET", base + "/bands?page=0"), 400)
    check_error("GET page=x -> 400", call("GET", base + "/bands?page=x"), 400)
    check_error("GET unknown sort field -> 400", call("GET", base + "/bands?sort=foo,asc"), 400)
    check_error("GET bad sort direction -> 400", call("GET", base + "/bands?sort=name,up"), 400)
    check_error("GET unknown filter -> 400", call("GET", base + "/bands?" + q({"filter[foo]": "1"})), 400)
    check_error("GET bad genre filter -> 400", call("GET", base + "/bands?" + q({"filter[genre]": "ROCK"})), 400)
    check_error("GET bad date filter -> 400", call("GET", base + "/bands?" + q({"filter[creationDate]": "yesterday"})), 400)
    check_error("GET gte=0 -> 400", call("GET", base + "/bands?" + q({"filter[numberOfParticipants][gte]": "0"})), 400)
    s, h, b = call("GET", f"{base}/bands?" + q({"filter[creationDate]": a.findtext("creationDate"), "filter[id]": a_id}))
    check("GET filter[creationDate] exact", s == 200 and xml(b).findtext("totalElements") == "1", b[:200])

    # --- special operations
    s, h, b = call("GET", base + "/bands/participants/sum")
    check("sum 200 <participantsSum><sum>", s == 200 and xml(b).tag == "participantsSum"
          and int(xml(b).findtext("sum")) >= 16, b[:200])
    s, h, b = call("GET", base + "/bands/search/by-name-prefix?" + q({"prefix": tag}))
    r = xml(b)
    check("prefix search bare <musicBands>", s == 200 and r.tag == "musicBands" and r.find("items") is None
          and r.find("page") is None and len(r.findall("musicBand")) == 4, b[:300])
    s, h, b = call("GET", base + "/bands/search/by-name-prefix?" + q({"prefix": tag.lower()}))
    check("prefix search case-sensitive", s == 200 and len(xml(b).findall("musicBand")) == 0, b[:200])
    s, h, b = call("GET", base + "/bands/search/by-name-prefix?" + q({"prefix": "%"}))
    check("prefix search % is literal", s == 200 and all(m.findtext("name").startswith("%") for m in xml(b).findall("musicBand")))
    check_error("prefix missing -> 400", call("GET", base + "/bands/search/by-name-prefix"), 400)
    check_error("prefix empty -> 400", call("GET", base + "/bands/search/by-name-prefix?prefix="), 400)
    s, h, b = call("GET", base + "/bands/frontmen/unique")
    r = xml(b)
    persons = [(p.findtext("name"), p.findtext("weight"), p.findtext("location/x"), p.findtext("location/y"),
                p.findtext("location/name")) for p in r.findall("person")]
    check("frontmen unique root <frontMen><person>", s == 200 and r.tag == "frontMen", b[:200])
    check("frontmen no duplicates", len(persons) == len(set(persons)))
    check("frontmen distinguishes location", ("Alex Rivers", "74", None, None, None) in persons
          and ("Alex Rivers", "74", "59.93", "30", "Санкт-Петербург") in persons, str(persons)[:300])

    # --- misc
    check_error("unknown path -> 404 XML", call("GET", base + "/nope"), 404)

    return tag, created


def cleanup(base, created):
    for i in created:
        call("DELETE", f"{base}/bands/{i}")


def test_delete(base):
    s, h, b = call("POST", base + "/bands", band_xml("ZzTest-delete"))
    i = int(xml(b).findtext("id"))
    s, h, b = call("DELETE", f"{base}/bands/{i}")
    check("DELETE 204 no body", s == 204 and b == "", f"-> {s} {b[:100]}")
    check_error("DELETE again -> 404", call("DELETE", f"{base}/bands/{i}"), 404)
    check_error("DELETE bad id -> 400", call("DELETE", base + "/bands/abc"), 400)
    check_error("GET deleted -> 404", call("GET", f"{base}/bands/{i}"), 404)


def test_grammy(base, mb):
    print(f"Grammy Service: {base}")
    s, h, b = call("POST", mb + "/bands", band_xml("ZzTest-grammy", participants=3, genre="SOUL",
                                                    front=person_xml("G", 70, (1.5, 2, "L"))))
    gid = int(xml(b).findtext("id"))
    s, h, b = call("POST", mb + "/bands", band_xml("ZzTest-grammy1", participants=1))
    one = int(xml(b).findtext("id"))
    s, h, b = call("POST", mb + "/bands", band_xml("ZzTest-grammyN"))
    none = int(xml(b).findtext("id"))
    try:
        s, h, b = call("POST", f"{base}/grammy/band/{gid}/participants/remove")
        r = xml(b) if s == 200 else None
        check("remove participant 200 -> 2", s == 200 and r.findtext("numberOfParticipants") == "2"
              and r.findtext("genre") == "SOUL" and r.findtext("frontMan/location/name") == "L", f"-> {s} {b[:300]}")
        s, h, b = call("GET", f"{mb}/bands/{gid}")
        check("remove persisted in service 1", xml(b).findtext("numberOfParticipants") == "2")
        check_error("remove with 1 participant -> 400", call("POST", f"{base}/grammy/band/{one}/participants/remove"), 400)
        check_error("remove with null participants -> 400", call("POST", f"{base}/grammy/band/{none}/participants/remove"), 400)
        s, h, b = call("GET", f"{mb}/bands/{one}")
        check("400 does not change band", xml(b).findtext("numberOfParticipants") == "1")
        check_error("remove missing band -> 404", call("POST", f"{base}/grammy/band/2147483647/participants/remove"), 404)
        check_error("remove bad id -> 400", call("POST", f"{base}/grammy/band/abc/participants/remove"), 400)
        check_error("remove id=0 -> 400", call("POST", f"{base}/grammy/band/0/participants/remove"), 400)

        s, h, b = call("POST", f"{base}/grammy/band/{gid}/reward/BRIT_POP")
        r = xml(b) if s == 201 else None
        check("reward 201 <grammyAward>", s == 201 and r.tag == "grammyAward" and r.findtext("bandId") == str(gid)
              and r.findtext("genre") == "BRIT_POP" and int(r.findtext("id")) > 0
              and r.findtext("awardedAt", "").endswith("Z"), f"-> {s} {b[:300]}")
        s2, h2, b2 = call("POST", f"{base}/grammy/band/{gid}/reward/BRIT_POP")
        check("reward again creates new record", s2 == 201 and r is not None and xml(b2).findtext("id") != r.findtext("id"))
        check_error("reward bad genre -> 400", call("POST", f"{base}/grammy/band/{gid}/reward/ROCK"), 400)
        check_error("reward bad id -> 400", call("POST", f"{base}/grammy/band/-5/reward/SOUL"), 400)
        check_error("reward missing band -> 404", call("POST", f"{base}/grammy/band/2147483647/reward/SOUL"), 404)
        check_error("grammy GET not allowed / unknown -> XML error", call("GET", f"{base}/grammy/nope"), 404)
    finally:
        for i in (gid, one, none):
            call("DELETE", f"{mb}/bands/{i}")


def test_redirects(urls):
    print("HTTP -> HTTPS redirects")
    for url in urls:
        try:
            s, h, b = call("GET", url)
        except Exception as e:  # noqa: BLE001
            check(f"redirect {url}", False, repr(e))
            continue
        loc = h.get("Location", "")
        check(f"redirect {url} -> {loc}", s in (301, 302, 307, 308) and loc.startswith("https://")
              and "<musicBand" not in b and "<grammyAward" not in b, f"-> {s} {b[:100]!r}")


def main():
    global OPENER
    p = argparse.ArgumentParser()
    p.add_argument("--musicband")
    p.add_argument("--grammy")
    p.add_argument("--http-redirect", action="append", default=[])
    p.add_argument("--cafile")
    a = p.parse_args()
    OPENER = make_opener(a.cafile)
    if a.musicband:
        tag, created = test_musicband(a.musicband)
        cleanup(a.musicband, created)
        test_delete(a.musicband)
    if a.grammy:
        test_grammy(a.grammy, a.musicband)
    if a.http_redirect:
        test_redirects(a.http_redirect)
    print(f"\npassed: {PASSED}, failed: {len(FAILED)}")
    for f in FAILED:
        print("  -", f)
    sys.exit(1 if FAILED else 0)


if __name__ == "__main__":
    main()
