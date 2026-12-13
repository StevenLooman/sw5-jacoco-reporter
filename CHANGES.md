# Changes

## [3.0.1](https://github.com/StevenLooman/sw5-jacoco-reporter/compare/3.0.0...3.0.1) (2026-12-13)


### Bug Fixes

* attribute instructions on line 0 to the right line ([6ec5b91](https://github.com/StevenLooman/sw5-jacoco-reporter/commit/6ec5b9164caba71a6a02cc5c736edc9ffe27de16))
* count package and report totals only once ([2162182](https://github.com/StevenLooman/sw5-jacoco-reporter/commit/216218292995d8af28e05b6c57da0e080d188058))
* keep the order of methods in reports stable ([41db4d2](https://github.com/StevenLooman/sw5-jacoco-reporter/commit/41db4d28fff0d7b238c25cd9a7bd2a81a3364ba4))
* omit line 0 from all coverage reports ([4fcdd48](https://github.com/StevenLooman/sw5-jacoco-reporter/commit/4fcdd48b8ebab7cab34711575d2b22d22b104cb5)), closes [#168](https://github.com/StevenLooman/sw5-jacoco-reporter/issues/168)
* reject multiple report options ([84655da](https://github.com/StevenLooman/sw5-jacoco-reporter/commit/84655da5c1bbb9ab3639acc45d12a91d96810c6f))
* show errors without a stack trace ([b342b88](https://github.com/StevenLooman/sw5-jacoco-reporter/commit/b342b88b3651cc33efdacd5239dd77c18fee2ad2))

## [3.0.0](https://github.com/StevenLooman/sw5-jacoco-reporter/compare/2.2.1...3.0.0) (2026-11-29)


### ⚠ BREAKING CHANGES

* sw5-jacoco-reporter now needs a Java 17 runtime.

### Features

* add --version and report the embedded JaCoCo version ([32da8c7](https://github.com/StevenLooman/sw5-jacoco-reporter/commit/32da8c72dd5db5c616ba641bf5221b7d52c11bf6))
* load multiple JaCoCo exec files ([2c2d637](https://github.com/StevenLooman/sw5-jacoco-reporter/commit/2c2d637db98e8e9ff60ada05fb6f500a5e5e7f98))
* report duplicate method definitions ([#97](https://github.com/StevenLooman/sw5-jacoco-reporter/issues/97)) ([c1aae53](https://github.com/StevenLooman/sw5-jacoco-reporter/commit/c1aae53def7f335bab3c68c9143c787415aee3b3))
* require Java 17, use ErrorProne + NullAway ([8c8929e](https://github.com/StevenLooman/sw5-jacoco-reporter/commit/8c8929ede068b1d3905b9778aa39ad3c0b73b1e5))


### Bug Fixes

* discard coverage data for abstract methods ([#100](https://github.com/StevenLooman/sw5-jacoco-reporter/issues/100)) ([5706319](https://github.com/StevenLooman/sw5-jacoco-reporter/commit/57063193fe2af7a71b26a8acd5c657aad69f26b6))


### Dependencies

* bump com.diffplug.spotless:spotless-maven-plugin from 2.44.5 to 3.12.0 ([#162](https://github.com/StevenLooman/sw5-jacoco-reporter/issues/162)) ([9b9eedf](https://github.com/StevenLooman/sw5-jacoco-reporter/commit/9b9eedfe8e9510dd5b12740d601a17a3ffa137f4))
* bump com.github.spotbugs:spotbugs-annotations from 4.9.8 to 4.10.5 ([#159](https://github.com/StevenLooman/sw5-jacoco-reporter/issues/159)) ([13d0b99](https://github.com/StevenLooman/sw5-jacoco-reporter/commit/13d0b993834c342abf167f099c94801289fb5b35))
* bump com.uber.nullaway:nullaway from 0.14.3 to 0.14.4 ([#158](https://github.com/StevenLooman/sw5-jacoco-reporter/issues/158)) ([236a5ce](https://github.com/StevenLooman/sw5-jacoco-reporter/commit/236a5cec35bf49281700fe775dc3bd6462ff47a7))
* bump jacoco.version from 0.8.15 to 0.8.16 ([#161](https://github.com/StevenLooman/sw5-jacoco-reporter/issues/161)) ([af42587](https://github.com/StevenLooman/sw5-jacoco-reporter/commit/af42587d778e09a1cef9f564edbdc5937fda3027))
* bump org.apache.maven.plugins:maven-surefire-plugin from 3.5.6 to 3.6.1 ([#157](https://github.com/StevenLooman/sw5-jacoco-reporter/issues/157)) ([31374f0](https://github.com/StevenLooman/sw5-jacoco-reporter/commit/31374f0960212a4bbe183f38055fe645bd878a35))
* update asm to 9.11.1 ([32da8c7](https://github.com/StevenLooman/sw5-jacoco-reporter/commit/32da8c72dd5db5c616ba641bf5221b7d52c11bf6))
* update commons-cli to 1.11.0 ([32da8c7](https://github.com/StevenLooman/sw5-jacoco-reporter/commit/32da8c72dd5db5c616ba641bf5221b7d52c11bf6))
* update JaCoCo to 0.8.15 ([32da8c7](https://github.com/StevenLooman/sw5-jacoco-reporter/commit/32da8c72dd5db5c616ba641bf5221b7d52c11bf6))

## 2.2.1 (2024-05-09)

* Fix missing `packages` element in Cobertura report.

## 2.2.0 (2023-10-08)

* Add `--discard-non-magik` option to filter coverage on non-Magik sources.

## 2.1.2 (2023-10-03)

* Make `--product-path` optional. If not given, current directory is used.
* Prevent polluting paths with `./`.
* Don't try to convert non-Smallworld/Magik packages.

## 2.1.1 (2023-09-26)

* Fix resolving magik file paths in sub-products.
* Fix sources-element in Cobertura-XML by including product paths too.
* Fix fixing source filenames when using `--discard-executable` option.

## 2.1.0 (2023-09-25)

* Rename `--xml`-parameter to `--jacoco-xml`-parameter, and rename `XmlReportGenerator` to `JacocoXmlReportGenerator`.
* Add `--sonar-xml` to generate the SonarQube "Generic test coverage report format".
* Add `--cobertura-xml` to generate the Cobertura coverage format.
* Speed up creation of HTML report.

## 2.0.2 (2023-08-21)

* Fix error where JaCoCo coverage for a class, but the class is not known.
* Cache class dependency map, severely speeding up conversion.

## 2.0.1 (2023-01-25)

* Fix extracting proc name crashing on `proc`-method calls

## 2.0.0 (2023-01-24)

* Merge primary with subsidiary classes
* Better separation of lines hit from primary classes, while constructs are stored on subsidiary classes
* Refactoring

## 1.1.0 (2023-01-19)

* Fix entry point
* Update dependencies
* Fix method names in XML
* Rename option `--filter-primary` to `--discard-executable`
* Rename option `--product-dir` to `--product-path`
* Support multiple product dirs
* Support procs
* Properly discard lines from executable classes
* Make bundle name configurable with option `--bundle-name`
* Refactoring

## 1.0.0 (2021-08-29)

* Initial version
