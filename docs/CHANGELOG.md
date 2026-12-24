## Changelog for v1.0.2

- Update to JAVET 4.1.0
- Update to maven central portal
- Fix sonatype changes
- Update to JAVET 6.0.3
- Split demat into modules: `demat-core` (specifications, JSON and HTML exports, no JavaScript engine) and `demat`
  (`demat-core` with the Javet engine, same artifact as before).
- `JavascriptEngine` moves to `org.orbisgis.demat.javet`; the methods of `Plot` throw `IOException` (no more
  `JavetException`)
- The published jar is no more replaced by a jar with all the dependencies (maven-assembly-plugin removed)
- SVG files are written in UTF-8
