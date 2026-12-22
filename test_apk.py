"""Check the contents of a trusted local Pycore build only."""
import contextlib
import io
import json
import zipfile

seen = set()


def check(row):
    _, _, code, options, answer, hint, explanation = row[:7]
    assert code not in seen, code
    seen.add(code)
    assert hint and explanation and len(set(options)) == 4
    with contextlib.redirect_stdout(io.StringIO()) as buf:
        exec(code, {})
    assert buf.getvalue().strip() == options[answer], row


with zipfile.ZipFile("build/Pycore.apk") as apk:
    def read(name):
        return json.loads(apk.read("assets/" + name + ".json"))

    for row in read("puzzles"):
        check(row)
    topics = read("topics")
    assert len(set(topics)) == len(topics) == 21
    for n, topic in enumerate(topics):
        titles = set()
        for block in range(4):
            rows = read(f"topic{n}_{block}")
            assert len(rows) == 50
            for row in rows:
                assert row[1] == topic and 0 <= row[7] < 4
                titles.add(row[0])
                check(row)
        assert len(titles) >= 3
        print(topic, 200, len(titles), "templates")
    for level in range(4):
        for block in range(128):
            rows = read(f"daily{level}_{block}")
            assert len(rows) == 64
            for row in rows:
                check(row)
print(len(seen), "distinct verified snippets")
