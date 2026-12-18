package noppes.npcs.controllers.scripts;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import javax.script.ScriptEngine;
import javax.script.ScriptEngineFactory;

public class RhinoCompatEngineFactory implements ScriptEngineFactory {

   @Override public String getEngineName() { return "RhinoCompat"; }
   @Override public String getEngineVersion() { return "1.9.3"; }
   @Override public List<String> getExtensions() { return Collections.singletonList("js"); }
   @Override public List<String> getMimeTypes() { return Arrays.asList("application/javascript", "application/rhino"); }
   @Override public List<String> getNames() { return Arrays.asList("rhino", "ECMAScript", "js"); }
   @Override public String getLanguageName() { return "ECMAScript"; }
   @Override public String getLanguageVersion() { return "ES6"; }
   @Override public Object getParameter(String key) { return null; }
   @Override public String getMethodCallSyntax(String obj, String method, String... args) { return obj + "." + method + "(" + String.join(",", args) + ")"; }
   @Override public String getOutputStatement(String toDisplay) { return "print(" + toDisplay + ")"; }
   @Override public String getProgram(String... statements) { return String.join("\n", statements); }
   @Override public ScriptEngine getScriptEngine() { return new RhinoCompatEngine(this); }
}
