# Demat



Demat is a French Brittany word to said Hello (http://devri.bzh/dictionnaire/d/demat/).

Demat is a java library to generate [Vega-lite](https://vega.github.io/vega-lite/) representations.

Demat uses the excellent [JAVET](https://github.com/caoccao/Javet) library to execute JS code.

# Modules

| Artifact | Content |
| --- | --- |
| `org.orbisgis:demat-core` | The specifications, the JSON and HTML exports (`toJSON`, `toHTML`, `show`). No JavaScript engine: `toSVG` and `toPNG` use the engine of another module or of the application. |
| `org.orbisgis:demat` | `demat-core` with the Javet engine for `toSVG` and `toPNG`, and the native libraries of Javet for Linux and Windows (x86_64). Same artifact as before 1.0.2. |

`demat-core` is enough to build the specifications and to display them in a browser: a light dependency for an
application having its own display (a web view...).

The tables of [orbisdata](https://github.com/orbisgis/orbisdata) (`ITable`) can be used as data of the
specifications: orbisdata is an optional dependency, the applications using it have it already.

## Native libraries of Javet

Javet runs V8 (without Node.js) with a native library, one per system (`javet-v8-<os>-<arch>`). `demat` declares the ones of Linux and
Windows (x86_64). To download only the one of your system, or to use another system (macOS, ARM), exclude them and add
yours:

```groovy
@GrabExclude('com.caoccao.javet:javet-v8-windows-x86_64')
@Grab(group = 'org.orbisgis', module = 'demat', version = '1.0.2')
```

```xml
<dependency>
    <groupId>org.orbisgis</groupId>
    <artifactId>demat</artifactId>
    <version>1.0.2</version>
    <exclusions>
        <exclusion>
            <groupId>com.caoccao.javet</groupId>
            <artifactId>javet-v8-windows-x86_64</artifactId>
        </exclusion>
    </exclusions>
</dependency>
```

The data read from a web address (`"data": {"url": "https://..."}`) are downloaded by demat before the rendering:
the V8 runtime cannot download.

## Another engine

An application can render the charts with its own engine (a web browser running vega-lite...):

```java
Renderers.set("Browser", spec -> browser.toSvg(spec)); // spec: Vega-Lite JSON, result: SVG document
```

or by implementing `org.orbisgis.demat.VegaRenderer`, registered in
`META-INF/services/org.orbisgis.demat.VegaRenderer`. `toPNG` rasterizes the SVG of the engine.


# Use it

Let's run this script with Groovy to draw a simple bar chart and save it in a svg file.

```groovy
@Grab(group = 'org.orbisgis', module = 'demat', version = '1.0.0')

import static org.orbisgis.demat.Plot.*

def spec = [
        description:"A simple bar chart with embedded data.",
        data: [values: [
                ["a": "A", "b": 28], ["a": "B", "b": 55], ["a": "C", "b": 43],
                ["a": "D", "b": 91], ["a": "E", "b": 81], ["a": "F", "b": 53],
                ["a": "G", "b": 19], ["a": "H", "b": 87], ["a": "I", "b": 52]]
        ],
        mark:"bar",
        encoding : [x : [field:"a",axis:[labelAngle:0],type:"nominal"],
                    y:  [field:"b","type":"quantitative"]]]
toSVG(spec,  "/tmp/bar_chart.svg")
```

shows https://vega.github.io/vega-lite/examples/bar.html

Use online data.

```groovy
@Grab(group = 'org.orbisgis', module = 'demat', version = '1.0.0')

import static org.orbisgis.demat.Plot.*

def spec=[
        "height":500,"width":500,
        "projection":["type" : "albersUsa"],
        "data":["url": "https://raw.githubusercontent.com/vega/vega-datasets/refs/heads/main/data/us-10m.json",
                "format": [
                    "type": "topojson",
                    "feature": "counties"
                ]],
        "transform": [["lookup": "id",
                       "from": [
                        "data": [
                                "url": "https://raw.githubusercontent.com/vega/vega-datasets/refs/heads/main/data/unemployment.tsv"],
                        "key": "id",
                        "fields": ["rate"]]
                      ]],
        "mark": "geoshape",
        "encoding": [
            "color": [
                "field": "rate",
                "type": "quantitative"
            ]
            ]
        ]
toSVG(spec,  "/tmp/bar_chart.svg")
```
shows https://vega.github.io/vega-lite/examples/geo_choropleth.html
