package com.upc.common.utils;

import lombok.Data;
import lombok.experimental.Accessors;
import org.springframework.stereotype.Component;

@Data
@Accessors(chain = true)
//@Component
public class UserUtils {

    private static final ThreadLocal<SessionInfo> LOCAL = new ThreadLocal<>();

    public static void set(SessionInfo data) {
        LOCAL.set(data);
    }

    public static SessionInfo get() {
        return LOCAL.get();
    }

    public static void clear() {
        LOCAL.remove();
    }

//    public static UserInfoToSpringBoot userInfoToSpringBoot;

//    public UserUtils(UserInfoToSpringBoot userInfoToSpringBoot) {
//        UserUtils.userInfoToSpringBoot = userInfoToSpringBoot;
//    }

//    public static UserInfoToSpringBoot get() {
//        return userInfoToSpringBoot;
//    }
}
