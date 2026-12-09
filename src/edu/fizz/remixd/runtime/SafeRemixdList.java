package edu.fizz.remixd.runtime;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class SafeRemixdList extends CopyOnWriteArrayList implements RemixdListBase, RemixdComplexType {

    public SafeRemixdList(RemixdList original) {
        super(original);
    }

    @Override
    public String toString() {
        return remixdListBaseToString(this);
    }

    @Override
    public String toString(List<RemixdComplexType> callerStack, StringBuilder inTabs) {
        return remixdListBaseToString(this, callerStack, inTabs);
    }

}
