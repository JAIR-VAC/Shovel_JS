"""Compara el código de 1.20.1 y 1.21.1 archivo por archivo.

Las dos versiones comparten casi todo el código. Este script dice qué archivos existen en una sola
versión y cuántas líneas cambian en los que existen en las dos, para portar cada cambio sin perder
ninguno.

Uso (desde la raíz del repo):
    python tools/compare_versions.py                  resumen de todo src/
    python tools/compare_versions.py client/gui       solo lo que está bajo esa ruta
    python tools/compare_versions.py --min 1          oculta los archivos idénticos (por defecto)
    python tools/compare_versions.py --all            muestra también los idénticos
    python tools/compare_versions.py --diff client/gui/KveGuiStyle.java
                                                      diff completo de un archivo

Las rutas son relativas a src/main/java/com/kve (o src/test/java/com/kve con --test).
Los finales de línea (CRLF/LF) no cuentan como diferencia.
"""
import argparse
import difflib
import os
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
VERSIONS = ("1.20.1", "1.21.1")


def base(version, test):
    return os.path.join(ROOT, version, "src", "test" if test else "main", "java", "com", "kve")


def read_lines(path):
    with open(path, encoding="utf-8", errors="replace") as fh:
        return fh.read().replace("\r\n", "\n").split("\n")


def collect(version, test, prefix):
    root = base(version, test)
    out = set()
    for dp, _, fs in os.walk(root):
        for f in fs:
            if f.endswith(".java"):
                rel = os.path.relpath(os.path.join(dp, f), root).replace("\\", "/")
                if rel.startswith(prefix):
                    out.add(rel)
    return out


def changed_lines(a, b):
    n = 0
    for line in difflib.unified_diff(a, b, lineterm="", n=0):
        if line.startswith(("+++", "---", "@@")):
            continue
        if line.startswith(("+", "-")):
            n += 1
    return n


def main():
    if hasattr(sys.stdout, "reconfigure"):
        sys.stdout.reconfigure(encoding="utf-8")
    ap =argparse.ArgumentParser(description="Compara 1.20.1 con 1.21.1.")
    ap.add_argument("prefix", nargs="?", default="", help="ruta bajo com/kve, ej. client/gui")
    ap.add_argument("--test", action="store_true", help="comparar src/test en vez de src/main")
    ap.add_argument("--all", action="store_true", help="incluir archivos idénticos")
    ap.add_argument("--diff", metavar="RUTA", help="mostrar el diff de un archivo")
    args = ap.parse_args()

    if args.diff:
        pa = os.path.join(base(VERSIONS[0], args.test), args.diff)
        pb = os.path.join(base(VERSIONS[1], args.test), args.diff)
        for p in (pa, pb):
            if not os.path.exists(p):
                sys.exit("No existe: " + p)
        sys.stdout.writelines(line + "\n" for line in difflib.unified_diff(
            read_lines(pa), read_lines(pb), VERSIONS[0] + "/" + args.diff, VERSIONS[1] + "/" + args.diff, lineterm=""))
        return

    a = collect(VERSIONS[0], args.test, args.prefix)
    b = collect(VERSIONS[1], args.test, args.prefix)
    only_a, only_b, both = sorted(a - b), sorted(b - a), sorted(a & b)

    rows = []
    identical = 0
    for rel in both:
        n = changed_lines(read_lines(os.path.join(base(VERSIONS[0], args.test), rel)),
                          read_lines(os.path.join(base(VERSIONS[1], args.test), rel)))
        if n == 0:
            identical += 1
            if not args.all:
                continue
        rows.append((n, rel))
    rows.sort(key=lambda r: (-r[0], r[1]))

    print("En las dos versiones: %d (idénticos: %d, distintos: %d)" % (len(both), identical, len(both) - identical))
    if rows:
        print("\nLíneas distintas  Archivo")
        for n, rel in rows:
            print("%15d  %s" % (n, rel))
    if only_a:
        print("\nSolo en %s (%d):" % (VERSIONS[0], len(only_a)))
        for rel in only_a:
            print("  " + rel)
    if only_b:
        print("\nSolo en %s (%d):" % (VERSIONS[1], len(only_b)))
        for rel in only_b:
            print("  " + rel)


if __name__ == "__main__":
    main()
