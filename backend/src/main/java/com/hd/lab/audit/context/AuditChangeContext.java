package com.hd.lab.audit.context;

import java.util.Collection;
import java.util.List;

public final class AuditChangeContext {
    private static final ThreadLocal<String> VALUE = new ThreadLocal<>();
    private AuditChangeContext() { }
    public static void clear() { VALUE.remove(); }
    public static void set(Object before, Object after) { VALUE.set("{\"before\":"+json(before)+",\"after\":"+json(after)+"}"); }
    public static String take() { String value=VALUE.get(); VALUE.remove(); return value; }
    private static String json(Object value) {
        if(value==null)return "null";
        if(value instanceof Collection<?> collection){List<String> values=collection.stream().map(String::valueOf).sorted().toList();return "["+String.join(",",values.stream().map(AuditChangeContext::quote).toList())+"]";}
        return quote(String.valueOf(value));
    }
    private static String quote(String value){return "\""+value.replace("\\","\\\\").replace("\"","\\\"")+"\"";}
}
