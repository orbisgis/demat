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
- orbisdata (`data-api`) is an optional dependency of `demat-core`: the tables of orbisdata (`ITable`) in the
  specifications are serialized only when it is in the classpath (an application passing `ITable` has it)
- The HTML export writes the page without j2html (dependency removed): a `<!DOCTYPE html>` page in UTF-8, the
  libraries referenced with `file:` URLs (valid on Windows), the spec escaped in the script (a `</script>` in a
  title or a value no more breaks the page)
- The Javet engine runs V8 without Node.js (native libraries `javet-v8-*` in place of `javet-node-*`, lighter).
- Local files: only the `data` objects are read (a `url` channel of an image mark no more fails), the data of the
  lookups and of the nested views too
