package cohorthub.android;

import android.app.Application;

/** Starts once when the app opens and keeps the one shared copy of the data. */
public class App extends Application {

    private static Repo repo;

    @Override
    public void onCreate() {
        super.onCreate();
        repo = new Repo(this);
    }

    public static Repo repo() {
        return repo;
    }
}
