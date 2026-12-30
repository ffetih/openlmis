#!/usr/bin/env python3
"""Reads two outputs of "gradlew dependencies" and prints what changed, as tables for the documentation."""
import re
import sys

LINE = re.compile(r'^((?:[|] {4}| {5})*)[+\\]--- ([\w.-]+:[\w.-]+)(?::(\{strictly [^}]*\}|\S+))?(?: -> (\S+))?')


def read(file):
    """Returns the version of every library, and the names of those that build.gradle itself asks for."""
    versions, direct = {}, set()
    for line in open(file, encoding='utf-8'):
        if 'FAILED' in line:
            sys.exit(f'{file}: not resolved: {line.strip()}')
        match = LINE.match(line)
        if match:
            depth, name, wanted, selected = match.groups()
            versions[name] = re.sub(r'^\{strictly (.*)\}$', r'\1', selected or wanted or '?')
            if not depth:
                direct.add(name)
    if not versions:
        sys.exit(f'{file}: no libraries found')
    return versions, direct


def older_than_wanted(file):
    """Returns the libraries that another one wants newer than what was taken, with the newest wish."""
    def number(version):
        # 4.2.0-RC1 is not newer than 4.2.0
        return [int(part) for part in re.split(r'-(?:RC|M|SNAPSHOT)', version)[0].split('.') if part.isdigit()]

    result = {}
    for line in open(file, encoding='utf-8'):
        match = LINE.match(line)
        if match and match.group(3) and match.group(4):
            _, name, wanted, selected = match.groups()
            if number(selected) < number(wanted) and number(wanted) > number(result.get(name, ('0',))[0]):
                result[name] = (wanted, selected)
    return result


def table(title, columns, rows):
    print(f'\n.{title}\n[%collapsible]\n====\n[cols="{columns}"]\n|===')
    for row in rows:
        print('| ' + ' | '.join(row))
    print('|===\n====')


old, old_direct = read(sys.argv[1])
new, new_direct = read(sys.argv[2])
gone, added = sorted(old.keys() - new.keys()), sorted(new.keys() - old.keys())
both = sorted(old.keys() & new.keys())
changed = [name for name in both if old[name] != new[name]]
same = [name for name in both if old[name] == new[name]]

print('// written by scripts/dependencies.sh, do not edit')
print(f'// before {len(old)}, now {len(new)}: changed {len(changed)}, gone {len(gone)}, new {len(added)}, same {len(same)}')
older = older_than_wanted(sys.argv[2])
for name, (wanted, selected) in sorted(older.items()):
    print(f'// older than wanted: {name} {wanted} -> {selected}')
print(f'\nBefore there were {len(old)} libraries, now there are {len(new)}. Of those, {len(changed)} have another version,')
print(f'{len(added)} are new and {len(same)} are the same. {len(gone)} are gone.')
print('\n=== What build.gradle asks for\n\n[cols="3,1,1"]\n|===\n| Library | before | now\n')
for name in sorted(old_direct | new_direct):
    print(f'| {name} | {old[name] if name in old_direct else "-"} | {new[name] if name in new_direct else "-"}')
print('|===\n\n=== Everything, with what comes along')
table(f'Another version ({len(changed)})', '3,1,1', [('*Library*', '*before*', '*now*')] + [(n, old[n], new[n]) for n in changed])
table(f'New ({len(added)})', '3,1', [(n, new[n]) for n in added])
table(f'Gone ({len(gone)})', '3,1', [(n, old[n]) for n in gone])
table(f'The same ({len(same)})', '3,1', [(n, new[n]) for n in same])
if older:
    print('\n=== Older than another library wants\n\nThe version of Spring Boot or of `build.gradle` won. Most of the time that is fine.')
    table(f'Older ({len(older)})', '3,1,1', [('*Library*', '*wanted*', '*taken*')] + [(n, *older[n]) for n in sorted(older)])
