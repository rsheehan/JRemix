package edu.fizz.remixd.runtime;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class RemixdList<Expression> extends ArrayList implements RemixdListBase, RemixdComplexType {

    public RemixdList() {
        super();
    }

    public RemixdList(Collection<Expression> c) {
        super(c);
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
