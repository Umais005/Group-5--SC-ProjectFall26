package view;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import model.Users.User;

/** One function (tab) of a screen: who may use it and how to build it. */
public final class ScreenFunction {
    public final String name, who;
    public final Predicate<User> allowed;
    public final Supplier<FunctionPanel> create;

    public ScreenFunction(String name, String who, Predicate<User> allowed, Supplier<FunctionPanel> create) {
        this.name = name;
        this.who = who;
        this.allowed = allowed;
        this.create = create;
    }
}

