package co.il.communication;

import org.json.JSONObject;


//User is a static class that is made so the client will have easy access
//to the data of the user he is logged in to.
public class User {
    private static JSONObject userData;
    public static JSONObject getUserData(){
        return userData;
    }
    public static void setUserData(JSONObject newUserData){
        userData = newUserData;
    }
    public static void resetUserData(){
        userData = null;
    }
}
