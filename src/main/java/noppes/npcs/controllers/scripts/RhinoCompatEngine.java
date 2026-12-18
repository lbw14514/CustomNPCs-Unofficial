package noppes.npcs.controllers.scripts;

import java.io.PrintWriter;
import java.io.Reader;
import java.util.Map;
import javax.script.Bindings;
import javax.script.Invocable;
import javax.script.ScriptContext;
import javax.script.ScriptEngine;
import javax.script.ScriptEngineFactory;
import javax.script.ScriptException;
import javax.script.SimpleScriptContext;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.ContextFactory;
import org.mozilla.javascript.Function;
import org.mozilla.javascript.Scriptable;
import org.mozilla.javascript.ScriptableObject;

public class RhinoCompatEngine implements ScriptEngine, Invocable {

   private static final ContextFactory FACTORY = new ContextFactory();
   private static final String PRELUDE = String.join("\n",
         "(function(){",
         "  if (typeof Java !== 'undefined' && Java && Java.type) { return; }",
         "  var J = {};",
         "  J.type = function(name) {",
         "    var parts = String(name).split('.');",
         "    var obj = Packages;",
         "    for (var i = 0; i < parts.length; i++) { obj = obj[parts[i]]; }",
         "    return obj;",
         "  };",
         "  J.to = function(arr, typeName) {",
         "    var t = String(typeName).replace('[]', '');",
         "    var cls = t === 'byte' ? java.lang.Byte.TYPE : t === 'short' ? java.lang.Short.TYPE : t === 'int' ? java.lang.Integer.TYPE : t === 'long' ? java.lang.Long.TYPE : t === 'float' ? java.lang.Float.TYPE : t === 'double' ? java.lang.Double.TYPE : t === 'boolean' ? java.lang.Boolean.TYPE : t === 'char' ? java.lang.Character.TYPE : java.lang.Class.forName(t);",
         "    var out = java.lang.reflect.Array.newInstance(cls, arr.length);",
         "    for (var i = 0; i < arr.length; i++) {",
"      if (t === 'byte') { java.lang.reflect.Array.setByte(out, i, arr[i]); }",
"      else if (t === 'short') { java.lang.reflect.Array.setShort(out, i, arr[i]); }",
"      else if (t === 'int') { java.lang.reflect.Array.setInt(out, i, arr[i]); }",
"      else if (t === 'long') { java.lang.reflect.Array.setLong(out, i, arr[i]); }",
"      else if (t === 'float') { java.lang.reflect.Array.setFloat(out, i, arr[i]); }",
"      else if (t === 'double') { java.lang.reflect.Array.setDouble(out, i, arr[i]); }",
"      else if (t === 'boolean') { java.lang.reflect.Array.setBoolean(out, i, !!arr[i]); }",
"      else if (t === 'char') { java.lang.reflect.Array.setChar(out, i, String(arr[i]).charAt(0)); }",
"      else { java.lang.reflect.Array.set(out, i, arr[i]); }",
"    }",
         "    return out;",
         "  };",
         "  J.from = function(obj) {",
         "    if (obj === null || obj === undefined) { return null; }",
         "    var len = java.lang.reflect.Array.getLength(obj);",
         "    var out = [];",
         "    for (var i = 0; i < len; i++) { out.push(java.lang.reflect.Array.get(obj, i)); }",
         "    return out;",
         "  };",
         "  this.Java = J;",
         "  this.print = function() {",
         "    if (__writer != null) {",
         "      var s = '';",
         "      for (var i = 0; i < arguments.length; i++) { if (i > 0) { s += ' '; } s += String(arguments[i]); }",
         "      __writer.println(s);",
         "    }",
         "  };",
         "})();"
   );

   private final ScriptEngineFactory factory;
   private final ScriptContext context = new SimpleScriptContext();
   private ScriptableObject scope;
   private boolean preludeLoaded;

   public RhinoCompatEngine(ScriptEngineFactory factory) {
      this.factory = factory;
   }

   @Override public Object eval(String script, ScriptContext ctx) throws ScriptException { return doEval(script, ctx); }

   @Override public Object eval(Reader reader, ScriptContext ctx) throws ScriptException {
      StringBuilder sb = new StringBuilder();
      try {
         char[] buf = new char[4096];
         int n;
         while ((n = reader.read(buf)) >= 0) { sb.append(buf, 0, n); }
      } catch (Exception e) { throw new ScriptException(e); }
      return doEval(sb.toString(), ctx);
   }

   @Override public Object eval(String script) throws ScriptException { return doEval(script, getContext()); }

   @Override public Object eval(Reader reader) throws ScriptException { return eval(reader, getContext()); }

   @Override public Object eval(String script, Bindings n) throws ScriptException { return doEval(script, getContext()); }

   @Override public Object eval(Reader reader, Bindings n) throws ScriptException { return eval(reader); }

   private Object doEval(String script, ScriptContext ctx) throws ScriptException {
      try (Context cx = FACTORY.enterContext()) {
         cx.setLanguageVersion(Context.VERSION_ES6);
         ScriptableObject root = ensureScope(cx, ctx);
         syncBindings(cx, root, ctx);
         PrintWriter writer = writerOf(ctx);
         setWriter(cx, root, writer);
         Object ret = cx.evaluateString(root, script, "<script>", 1, null);
         return Context.jsToJava(ret, Object.class);
      } catch (Exception e) {
         throw new ScriptException(e);
      }
   }

   private static void setWriter(Context cx, ScriptableObject root, PrintWriter writer) {
      if (writer == null) { root.put("__writer", root, null); return; }
      root.put("__writer", root, Context.javaToJS(writer, root));
   }

   private static PrintWriter writerOf(ScriptContext ctx) {
      Object w = ctx.getWriter();
      if (w instanceof PrintWriter pw) { return pw; }
      return null;
   }

   private ScriptableObject ensureScope(Context cx, ScriptContext ctx) throws ScriptException {
      if (scope == null) {
         scope = cx.initStandardObjects();
         cx.evaluateString(scope, PRELUDE, "<prelude>", 1, null);
         preludeLoaded = true;
      }
      if (!preludeLoaded) {
         cx.evaluateString(scope, PRELUDE, "<prelude>", 1, null);
         preludeLoaded = true;
      }
      return scope;
   }

   private void syncBindings(Context cx, ScriptableObject root, ScriptContext ctx) {
      Bindings bindings = ctx.getBindings(ScriptContext.ENGINE_SCOPE);
      if (bindings == null) { return; }
      for (Map.Entry<String, Object> entry : bindings.entrySet()) {
         if (entry.getKey().equals("__writer")) { continue; }
         Object wrapped = Context.javaToJS(entry.getValue(), root);
         ScriptableObject.putProperty(root, entry.getKey(), wrapped);
      }
   }

   @Override
   public ScriptEngineFactory getFactory() { return factory; }

   @Override
   public Bindings createBindings() { return new javax.script.SimpleBindings(); }

   @Override
   public ScriptContext getContext() { return context; }

   @Override
   public void setContext(ScriptContext context) {
      if (context != null) { this.context.setBindings(context.getBindings(ScriptContext.ENGINE_SCOPE), ScriptContext.ENGINE_SCOPE); this.context.setBindings(context.getBindings(ScriptContext.GLOBAL_SCOPE), ScriptContext.GLOBAL_SCOPE); this.context.setWriter(context.getWriter()); this.context.setErrorWriter(context.getErrorWriter()); this.context.setReader(context.getReader()); }
   }

   @Override
   public Bindings getBindings(int scope) { return context.getBindings(scope); }

   @Override
   public void setBindings(Bindings bindings, int scope) { context.setBindings(bindings, scope); }

   @Override
   public Object get(String key) {
      try (Context cx = FACTORY.enterContext()) {
         ScriptableObject root = ensureScope(cx, getContext());
         return ScriptableObject.getProperty(root, key);
      } catch (ScriptException e) { return null; }
   }

   @Override
   public void put(String key, Object value) { context.setAttribute(key, value, ScriptContext.ENGINE_SCOPE); }

   @Override
   public Object invokeFunction(String name, Object... args) throws ScriptException, NoSuchMethodException {
      try (Context cx = FACTORY.enterContext()) {
         ScriptableObject root = ensureScope(cx, getContext());
         syncBindings(cx, root, getContext());
         PrintWriter writer = writerOf(getContext());
         setWriter(cx, root, writer);
         Object fn = ScriptableObject.getProperty(root, name);
         if (!(fn instanceof Function function)) { throw new NoSuchMethodException(name); }
         Object[] wrapped = new Object[args == null ? 0 : args.length];
         if (args != null) { for (int i = 0; i < args.length; i++) { wrapped[i] = Context.javaToJS(args[i], root); } }
         Object result = function.call(cx, root, root, wrapped);
         return Context.jsToJava(result, Object.class);
      } catch (NoSuchMethodException e) {
         throw e;
      } catch (Exception e) {
         throw new ScriptException(e);
      }
   }

   @Override
   public Object invokeMethod(Object thiz, String name, Object... args) throws ScriptException, NoSuchMethodException {
      if (!(thiz instanceof Scriptable target)) { throw new NoSuchMethodException(name); }
      try (Context cx = FACTORY.enterContext()) {
         ScriptableObject root = ensureScope(cx, getContext());
         Object fn = ScriptableObject.getProperty(target, name);
         if (!(fn instanceof Function function)) { throw new NoSuchMethodException(name); }
         Object[] wrapped = new Object[args == null ? 0 : args.length];
         if (args != null) { for (int i = 0; i < args.length; i++) { wrapped[i] = Context.javaToJS(args[i], root); } }
         Object result = function.call(cx, root, target, wrapped);
         return Context.jsToJava(result, Object.class);
      } catch (NoSuchMethodException e) {
         throw e;
      } catch (Exception e) {
         throw new ScriptException(e);
      }
   }

   @Override
   @SuppressWarnings("unchecked")
   public <T> T getInterface(Class<T> clasz) { return clasz == null ? null : (T) Context.jsToJava(scope, clasz); }

   @Override
   public <T> T getInterface(Object thiz, Class<T> clasz) { return null; }

   private static final class NullWriter extends PrintWriter {
      static final NullWriter INSTANCE = new NullWriter();
      NullWriter() { super(java.io.Writer.nullWriter()); }
   }
}
