package edu.fizz.remixd.runtime;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public interface RemixdListBase extends List {

    // default methods used by implementing classes

    default String remixdListBaseToString(RemixdComplexType value) {
        List<RemixdComplexType> callerStack = new ArrayList<>();
        callerStack.add(value);
        StringBuilder tabs = new StringBuilder();
        return remixdListBaseToString(value, callerStack, tabs);
    }

    default String remixdListBaseToString(RemixdComplexType value, List<RemixdComplexType> callerStack, StringBuilder inTabs) {
        StringBuilder tabs = new StringBuilder(inTabs);
        Iterator it = iterator();
        if (! it.hasNext())
            return "{}";

        StringBuilder sb = new StringBuilder();
        sb.append("{ ");
        Object item = it.next();
        for (;;) {
            if (item instanceof RemixdComplexType complexItem) {
                if (callerStack.contains(complexItem)) {
                    sb.append("REC_LIST");
                } else {
                    callerStack.add(value);
                    sb.append(complexItem.toString(callerStack, tabs));
                }
            } else if (item instanceof String stringItem)
                sb.append('"').append(stringItem).append('"');
            else
                sb.append(item);

            if (it.hasNext()) {
                sb.append(", ");
                item = it.next();
                if (item instanceof RemixdObject)
                    sb.append('\n');
            } else {
                return sb.append(" }").toString();
            }
        }
    }
}
