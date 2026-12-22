"""Run only on trusted puzzle sources. Each snippet executes as Python."""
import contextlib
import io
import json
from pathlib import Path

bank = json.loads(Path("assets/puzzles.json").read_text())
for name, topic, code, choices, answer, *_ in bank:
    with contextlib.redirect_stdout(io.StringIO()) as output:
        exec(code, {})
    assert len(set(choices)) == 4 and output.getvalue().strip() == choices[answer], name
print(f"Verified {len(bank)} puzzles")
