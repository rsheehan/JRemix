package edu.fizz.remixd.runtime;

import java.util.*;

public class SetElementExpression implements Expression {

    private final String listName;
    private final List listElementIds;
    private final Expression expression;

    /* Works with multiple dimension lists. */
    public SetElementExpression(String listName, List ids, Expression expression) {
        this.listName = listName;
        this.listElementIds = ids;
        this.expression = expression;
    }

    /* Added to enable listMap element expressions to be reference parameters. */
    public SetElementExpression(GetElementExpression getElementExpression, Expression expression) {
        listName = getElementExpression.listName;
        listElementIds = getElementExpression.listElementIds;
        this.expression = expression;
    }

    @Override
    public Object evaluate(Context context) throws InterruptedException, VarNotFoundException, FunctionNotFoundException {
        Object value = null;

        // don't evaluate the expression if it is a block
        if (expression instanceof Block) {
            value = expression;
        } else try {
            value = expression.evaluate(context);
        } catch (ReturnException exception) {
            System.err.println("ReturnException caught in result of set element statement.");
        }

        ArrayList indexes = (ArrayList) ((ArrayList)listElementIds).clone();
        Object elementId = indexes.removeFirst();
        Object id = null;
        try {
            id = ((Expression) elementId).evaluate(context); // 2
        } catch (ReturnException exception) {
            System.err.println("ReturnException caught in element of set element statement.");
        }
        Object listMap = null;
        try {
            listMap = context.retrieve(listName, false);
        } catch (VarNotFoundException _) {
        }
        try {
            if (listMap == null || // nothing stored in the ListMap yet
                    listMap instanceof RemixdNull ||
                    listMap instanceof RemixdMap map && map.isEmpty() ||
                    listMap instanceof RemixdList list && list.isEmpty()) {

                if (id instanceof Number numIndex) { // so a List
                    int index = numIndex.intValue();
                    context.assign(listName, makeList(context, index, indexes, value));
                } else { // a Map
                    String key = String.valueOf(id);
                    context.assign(listName, makeMap(context, key, indexes, value));
                }
            } else {
                if (listMap instanceof RemixdList nextList && id instanceof Number n)
                    setListComponentValue(context, nextList, n.intValue(), indexes, value);
                else if (listMap instanceof RemixdMap nextMap) {
                    String key = String.valueOf(id);
                    setMapComponentValue(context, nextMap, key, indexes, value);
                } else {
                    System.err.printf("'%s' cannot set index {%s}.%n", listName, id);
                }
            }
        } catch (ReturnException e) {
            System.err.println("ReturnException caught in makeList/makeMap of set element statement.");
        }
        return value;
    }

    /*
     Makes a list from this point on for all of the listIndexes and eventually assigns the value.
     */
    private RemixdList makeList(Context context, int index, ArrayList listIndexes, Object value) throws InterruptedException, ReturnException, VarNotFoundException, FunctionNotFoundException {
        RemixdList list = new RemixdList(Collections.nCopies(index, null));
        if (listIndexes.isEmpty()) { // end of indexes so store the value
            list.set(index - 1, value);
        } else { // more indexes to go
            ArrayList indexes = (ArrayList) listIndexes.clone();
            Object elementId = indexes.removeFirst();
            Object id = ((Expression) elementId).evaluate(context);
            if (id instanceof Number numIndex) { // the next part is a list
                int nextIndex = numIndex.intValue();
                list.set(index - 1, makeList(context, nextIndex, indexes, value));
            } else { // the next part is a map
                String key = (String) id;
                list.set(index - 1, makeMap(context, key, indexes, value));
            }
        }
        return list;
    }

    /*
     Makes a map from this point on for all of the listIndexes and eventually assigns the value.
    */
    private RemixdMap makeMap(Context context, String key, ArrayList listIndexes, Object value) throws InterruptedException, ReturnException, VarNotFoundException, FunctionNotFoundException {
        RemixdMap map = new RemixdMap();
        if (listIndexes.isEmpty()) { // end of indexes so store the value
            map.put(key, value);
        } else { // more indexes to go
            ArrayList indexes = (ArrayList) listIndexes.clone();
            Object elementId = indexes.removeFirst();
            Object id = ((Expression) elementId).evaluate(context);
            if (id instanceof Number numIndex) { // the next part is a list
                int nextIndex = numIndex.intValue();
                map.put(key, makeList(context, nextIndex, indexes, value));
            } else { // the next part is a map
                String newKey = (String) id;
                map.put(key, makeMap(context, newKey, indexes, value));
            }
        }
        return map;
    }

    private void setListComponentValue(Context context, RemixdList list, int index, ArrayList listIndexes, Object value) throws InterruptedException, ReturnException, VarNotFoundException, FunctionNotFoundException {
        while (list.size() < index)
            list.add(null);
        if (listIndexes.isEmpty()) { // end of indexes so store the value
            list.set(index - 1, value);
        } else { // more indexes to go
            Object listMap = list.get(index - 1);
            ArrayList indexes = (ArrayList) listIndexes.clone();
            Object elementId = indexes.removeFirst();
            Object id = ((Expression) elementId).evaluate(context);
            if (listMap == null || // nothing stored in the ListMap yet
                    listMap instanceof RemixdNull ||
                    listMap instanceof Map tMap && tMap.isEmpty() ||
                    listMap instanceof List tList && tList.isEmpty()) {
                if (id instanceof Number numIndex) { // the next part is a list
                    int nextIndex = numIndex.intValue();
                    list.set(index - 1, makeList(context, nextIndex, indexes, value));
                } else { // the next part is a map
                    String key = (String) id;
                    list.set(index - 1, makeMap(context, key, indexes, value));
                }
            } else {
                if (listMap instanceof RemixdList nextList)
                    setListComponentValue(context, nextList, ((Number)id).intValue(), indexes, value);
                else {
                    assert listMap instanceof HashMap;
                    setMapComponentValue(context, (HashMap)listMap, (String)id, indexes, value);
                }
            }
        }
    }

    private void setMapComponentValue(Context context, HashMap map, String key, ArrayList listIndexes, Object value) throws InterruptedException, ReturnException, VarNotFoundException, FunctionNotFoundException {
        if (listIndexes.isEmpty()) {
            map.put(key, value);
        } else { // more indexes to go
            Object listMap = map.get(key);
            ArrayList indexes = (ArrayList) listIndexes.clone();
            Object elementId = indexes.removeFirst();
            Object id = ((Expression) elementId).evaluate(context);
            if (listMap == null || // nothing stored in the ListMap yet
                    listMap instanceof RemixdNull ||
                    listMap instanceof Map tMap && tMap.isEmpty() ||
                    listMap instanceof List tList && tList.isEmpty()) {
                if (id instanceof Number numIndex) { // the next part is a list
                    int nextIndex = numIndex.intValue();
                    map.put(key, makeList(context, nextIndex, indexes, value));
                } else { // the next part is a map
                    String nextKey = (String) id;
                    map.put(key, makeMap(context, nextKey, indexes, value));
                }
            } else {
                if (listMap instanceof RemixdList nextList)
                    setListComponentValue(context, nextList, ((Number)id).intValue(), indexes, value);
                else {
                    assert listMap instanceof HashMap;
                    setMapComponentValue(context, (HashMap)listMap, (String)id, indexes, value);
                }
            }
        }
    }

    public String toString() {
        StringBuilder builder = new StringBuilder();
        builder.append("'").append(listName).append("'");
        for (Object listElement : listElementIds) {
            builder.append("{");
            builder.append(listElement.toString());
            builder.append("}");
        }
        builder.append(" : ");
        builder.append(expression.toString());
        return builder.toString();
    }

}
