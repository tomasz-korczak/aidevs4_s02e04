package pl.tomaszko.s02e04.service;

import org.springframework.stereotype.Component;

@Component
public class ExplorationRefetchTracker {

    private int counter;
    private boolean firstListDone;

    public void onListAction() {
        if (!firstListDone) {
            firstListDone = true;
            return;
        }
        counter++;
    }

    public void reset() {
        counter = 0;
    }

    public int getCounter() {
        return counter;
    }

    public boolean isLimitReached(int limit) {
        return counter >= limit;
    }
}
