"""Compile offline daily sets. Only developer-authored snippets run here."""
import contextlib
import io
import json
from pathlib import Path
from random import Random

# Title, topic, code, hint, explanation
SETS = [
[
("First things first","Arithmetic","x = {a}\nprint(x + {b} * {c})","Which operator goes first?","Multiply before adding x."),
("Find the middle","Lists","xs = [{a}, {b}, {c}]\nprint(xs[1] + xs[2])","Indexes begin at zero.","Add the second and third entries."),
("Left over","Numbers","x = {a} * {b}\nprint(x % {c})","% gives a remainder.","Divide the product by {c} and keep the remainder."),
("Trading places","Assignment","x, y = {a}, {b}\nx, y = y, x\nprint(x * {c} + y)","Track both names after the swap.","After swapping, x is {b} and y is {a}."),
("Choose a path","Conditions","x = {a}\nif x > {b}:\n    x += {c}\nelse:\n    x -= {c}\nprint(x)","Only one branch runs.","Add {c} if {a} exceeds {b}, otherwise subtract it."),
("Counting copies","Strings","s = 'py' * {b}\nprint(len(s) + {a} - {c})","Count characters, not copies.","Each copy contributes two characters. Add {a} and subtract {c}."),
("Last stop","Loops","x = {a}\nfor i in range({c}):\n    x += {b}\nprint(x)","Count the iterations.","Starting at {a}, add {b} exactly {c} times."),
("Highest bidder","Functions","nums = [{a}, {b}, {c}]\nprint(max(nums) - min(nums))","Find both extremes.","Subtract the smallest entry from the largest.")
],
[
("Every other","Slices","xs = [{a}, {b}, {c}, {d}]\nprint(sum(xs[1::2]))","Start at index one.","A step of two selects {b} and {d}."),
("Double duty","Lists","xs = [{a}, {b}]\nys = xs\nys.append({c})\nprint(sum(xs) + len(ys))","Are the lists independent?","Both names share all three entries. Add their sum and the length 3."),
("Missing value","Dictionaries","m = {{'x': {a}, 'y': {b}}}\nprint(m.get('z', {c}) + len(m))","Does get insert a key?","The missing key returns {c} and leaves two keys."),
("Backwards","Ranges","xs = range({a}, {b}, -{c})\nprint(sum(xs))","A negative step moves down.","Start at {a} and subtract {c} while above {b}. An empty range sums to zero."),
("Odd ones out","Loops","s = {a}\nfor i in range({b}, {d}):\n    if i % 2:\n        s += i\nprint(s)","When is the remainder truthy?","Add only odd values from {b} up to but excluding {d} to {a}."),
("Short circuit","Logic","x = {a} % {c}\nprint((x or {b}) + {d})","or can return a number.","Use the remainder if nonzero, otherwise {b}. Then add {d}."),
("Below zero","Numbers","x = -{a} * {c}\nprint(x // {b} + x % {b})","Floor rounds toward negative infinity.","Add the floored quotient to the nonnegative remainder."),
("One of each","Sets","xs = [{a}, {b}, {c}, {b}]\nprint(sum(set(xs)) - len(xs))","Watch for duplicates.","Sum each distinct value once, then subtract the original length 4.")
],
[
("Pair up","Iteration","a = [{a}, {b}, {c}]\nb = [{d}, {c}]\nprint(sum(x-y for x,y in zip(a,b)))","Which list ends first?","zip stops after two pairs. Add {a} minus {d} and {b} minus {c}."),
("Shared rows","Aliasing","rows = [[{a}]] * {c}\nrows[0].append({b})\nprint(sum(map(sum, rows)))","Count distinct inner lists.","All {c} references share one row containing {a} and {b}."),
("Filtering twice","Comprehensions","xs = range({b}, {d})\ny = [i % {c} for i in xs if i % 2]\nprint(sum(y) + {a})","Filter before taking remainders.","Keep odd inputs, sum their remainders modulo {c}, then add {a}."),
("Sticky defaults","Functions","def f(x, a=[{a}]):\n    a.append(x)\n    return sum(a)\nf({b})\nprint(f({c}))","When is the default created?","Both calls share the same list, so the final sum includes all three values."),
("Overwritten","Dictionaries","xs = [{a}, {b}, {c}, {d}]\nm = {{x % 2: x for x in xs}}\nprint(sum(m.values()))","How many keys are possible?","Only the last even and last odd entries survive, if present."),
("Halfway through","Iterators","it = iter([{a}, {b}, {c}, {d}])\nx = next(it)\nprint(sum(it) - x)","next consumes an item.","Subtract the first item from the sum of the remaining three."),
("Inner loop","Loops","s = {a}\nfor i in range({c}):\n    for j in range(i):\n        s += {b}\nprint(s)","Count inner iterations for each i.","The inner counts run from zero to {c} minus one. Multiply their sum by {b} and add {a}."),
("Index weight","Iteration","xs = [{a}, {b}, {d}]\np = enumerate(xs, {c})\nprint(sum(i*x for i,x in p))","Where does numbering begin?","Multiply successive items by {c}, {c}+1 and {c}+2 and sum.")
],
[
("Late binding","Closures","fs = [lambda: i + {b}\n      for i in [{a}, {c}, {d}]]\nprint(sum(f() for f in fs))","When is i read?","All three calls read the final i, {d}, then add {b} each."),
("Frozen names","Closures","x = {a}\nfs = [lambda i=i: i + x\n      for i in [{b}, {c}]]\nx = {d}\nprint(sum(f() for f in fs))","Compare i's default with x.","Each i is fixed at definition. Both calls use the updated x of {d}."),
("One pass","Generators","it = (x * {c} for x in [{a}, {b}, {d}])\nx = next(it)\nprint(sum(it) - sum(it) + x)","Track exhaustion across calls.","The first sum consumes the remaining products. The second is zero. Add the first product back."),
("Two exits","Exceptions","def f(x):\n    try:\n        return x + {b}\n    finally:\n        if x % {c}:\n            return {d}\nprint(f({a}))","Can finally replace a return?","A nonzero remainder overrides the pending return with {d}. Otherwise keep {a} + {b}."),
("Unwind","Recursion","def f(n):\n    if n <= 0:\n        return {b}\n    return n - f(n - {c})\nprint(f({a}))","Work back from the base case.","Step down by {c} to zero or below. Begin with {b}, then subtract the previous result from each n on the way back."),
("Shared cursor","Iterators","it = iter([{a}, {b}, {c}, {d}])\np = zip(it, it)\nprint(sum(x-y for x,y in p))","Both arguments share a cursor.","Each pair consumes two consecutive entries. Compute ({a} - {b}) + ({c} - {d})."),
("Shallow copy","Aliasing","a = [[{a}], [{b}]]\nb = a[:]\nb[0] += [{c}]\nb[1] = [{d}]\nprint(sum(map(sum, a)))","Compare mutation and rebinding.","The first shared row changes in place. Replacing the second row in b leaves {b} in a."),
("Paused state","Generators","x = {a}\ng = (i+x for i in [{b}, {c}])\ny = next(g)\nx = {d}\nprint(y - next(g))","When does the generator read x?","The first yield uses {a}, the second uses {d}. Subtract ({c} + {d}) from ({b} + {a}).")
]]
def compile_sets():
    out = Path("build/generated")
    out.mkdir(parents=True, exist_ok=True)
    seen = set()
    for tier, templates in enumerate(SETS):
        rng = Random(901 + tier)
        order = list(templates)
        for block in range(64):
            rows = []
            for _ in range(8):
                # Alternate four topics at a time to avoid consecutive repeats.
                for start in (0, 4):
                    group = rng.sample(order[start:start+4], 4)
                    for template in group:
                        while True:
                            args = dict(a=rng.randint(6,26), b=rng.randint(2,12),
                                        c=rng.randint(2,7), d=rng.randint(13,25))
                            title, topic, code, hint, why = [s.format(**args) for s in template]
                            if code not in seen:
                                seen.add(code)
                                break
                        with contextlib.redirect_stdout(io.StringIO()) as buf:
                            exec(code, {})
                        result = int(buf.getvalue())
                        offsets = rng.sample([-args['b'], -1, 1, args['b'], 2*args['b']], 3)
                        choices = [str(result + x) for x in offsets + [0]]
                        rng.shuffle(choices)
                        assert len(set(choices)) == 4
                        rows.append([title, topic, code, choices, choices.index(str(result)),
                                     hint, why + f" The output is {result}."])
            (out / f"daily{tier}_{block}.json").write_text(json.dumps(rows), encoding="utf8")
    compile_extra(out, seen)
    print(len(seen), "unique generated snippets executed")


def compile_extra(out, seen):
    from collections import defaultdict
    from itertools import cycle, islice
    rng = Random(34071)
    groups = defaultdict(list)
    levels = [[] for _ in SETS]
    for line in Path("topics.txt").read_text(encoding="utf8").splitlines():
        if not line or line.startswith("#"):
            continue
        level, topic, name, code, hint, why = line.split("|")
        item = (name, topic, code.replace("\\n", "\n"), hint, why, int(level))
        levels[int(level)].append(item)
        groups[topic].append(item)
    for level, templates in enumerate(SETS):
        for item in templates:
            groups[item[1]].append((*item, level))

    def make(template):
        for attempt in range(10000):
            args = dict(a=rng.randint(6,59), b=rng.randint(2,16),
                        c=rng.randint(2,8), d=rng.randint(17,55))
            title, topic, code, hint, why = [s.format(**args) for s in template[:5]]
            if code not in seen:
                seen.add(code)
                break
        else:
            raise ValueError(template)
        with contextlib.redirect_stdout(io.StringIO()) as buf:
            exec(code, {})
        result = int(buf.getvalue())
        alternatives = {result+i for i in (-1, 1, args["b"], -args["c"], 2, -2)}
        alternatives.update(args.values())
        alternatives.discard(result)
        choices = [str(i) for i in rng.sample(sorted(alternatives), 3)] + [str(result)]
        rng.shuffle(choices)
        assert len(set(choices)) == 4
        return [title, topic, code, choices, choices.index(str(result)), hint,
                why + f" The output is {result}.", template[5]]

    def write(name, data):
        (out / (name + ".json")).write_text(json.dumps(data), encoding="utf8")

    for level, templates in enumerate(levels):
        stream = cycle(rng.sample(templates, len(templates)))
        for block in range(64,128):
            write(f"daily{level}_{block}", [make(t) for t in islice(stream, 64)])
    write("topics", list(groups))
    for index, templates in enumerate(groups.values()):
        stream = cycle(templates)
        for block in range(4):
            write(f"topic{index}_{block}", [make(t) for t in islice(stream, 50)])
    print(len(groups), "topics x 200 practice questions")


if __name__ == "__main__":
    compile_sets()
