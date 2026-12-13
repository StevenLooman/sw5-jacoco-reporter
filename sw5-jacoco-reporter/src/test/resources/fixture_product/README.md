# Fixture product

The tests use the jar in `libs/` and the coverage in `jacoco.exec`.
After changing the Magik code, regenerate both from this directory, using Smallworld 5.3.6.1 and MUnit:

```sh
rm -rf libs jacoco.exec
/opt/smallworld/core/bin/share/runalias -a config/gis_aliases build
/opt/smallworld/core/bin/share/runalias -j -javaagent:/path/to/org.jacoco.agent-<jacoco_version>-runtime.jar=sessionid=fixture -a config/gis_aliases test
```

Remove `libs/` first: modules which already have a jar are not compiled again.
Use the agent of the JaCoCo version in the `pom.xml`.

The names of the compiled classes contain a number, which can change. Update these in `TestData.java`.
