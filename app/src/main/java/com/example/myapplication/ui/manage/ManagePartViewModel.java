package com.example.myapplication.ui.manage;

import android.database.sqlite.SQLiteConstraintException;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.viewmodel.CreationExtras;
import android.os.Handler;
import android.os.Looper;
import androidx.lifecycle.Observer;
import com.example.myapplication.domain.search.PartSearchIndex;
import java.util.Collections;
import java.util.List;
import com.example.myapplication.InventoryApp;
import com.example.myapplication.data.ItemDB;
import com.example.myapplication.data.PartRepository;
import com.example.myapplication.domain.auth.SessionManager;
import com.example.myapplication.domain.validation.InputValidator;

import java.util.concurrent.Executor;

//Management screen logic: find, adjust, add, and remove parts.
public class ManagePartViewModel extends ViewModel {

    private final LiveData<List<ItemDB>> allParts;

    private final Observer<List<ItemDB>> indexBuilder;

    private volatile PartSearchIndex index = new PartSearchIndex(Collections.emptyList());

    private volatile String lastQuery = "";

    private final MutableLiveData<List<ItemDB>> searchResults = new MutableLiveData<>(Collections.emptyList());

    private final Handler debounceHandler = new Handler(Looper.getMainLooper());

    static final long DEBOUNCE_MILLIS = 150;
    private Runnable pendingSearch;
    private final PartRepository repo;
    private final InputValidator validator;
    private final SessionManager session;
    private final Executor executor;

    // Which part is selected (null = none). The screen observes that part's database row.
    private final MutableLiveData<Integer> selectedId = new MutableLiveData<>(null);
    private final LiveData<ItemDB> selectedPart;

    // One-time messages for a Toast; reset to null after they're shown
    private final MutableLiveData<String> message = new MutableLiveData<>(null);

    public ManagePartViewModel(PartRepository repo, InputValidator validator, SessionManager session, Executor executor) {
        this.repo = repo;
        this.validator = validator;
        this.session = session;
        this.executor = executor;
        selectedPart = Transformations.switchMap(selectedId, id -> id == null ? new MutableLiveData<>(null) : repo.observeById(id));

        allParts = repo.observeAll();
        indexBuilder = parts -> executor.execute(() -> {
            index = new PartSearchIndex(parts);
            runSearch(lastQuery);
        });

        allParts.observeForever(indexBuilder);

    }

    //The screen uses this to decide which controls to show.
    public boolean isSupervisor() {
        return session.isSupervisor();
    }

    public LiveData<ItemDB> getSelectedPart() { return selectedPart; }
    public LiveData<String> getMessage()      { return message; }
    public void messageShown()                { message.setValue(null); }

    public void selectPart(int id) {
        selectedId.setValue(id);
    }

    public LiveData<List<ItemDB>> getSearchResults() {
        return searchResults;
    }

    // Called on every keystroke; waits until typing pauses, then searches off the main thread.
    public void search(String text) {
        lastQuery = text == null ? "" : text;
        if (pendingSearch != null) debounceHandler.removeCallbacks(pendingSearch);
        if (lastQuery.trim().isEmpty()) {
            searchResults.setValue(Collections.emptyList());
            return;
        }
        String query = lastQuery;
        pendingSearch = () -> executor.execute(() -> runSearch(query));
        debounceHandler.postDelayed(pendingSearch, DEBOUNCE_MILLIS);
    }

    private void runSearch(String query) {
        searchResults.postValue(query.trim().isEmpty()
                ? Collections.emptyList()
                : index.search(query));
    }

    @Override
    protected void onCleared() {
        allParts.removeObserver(indexBuilder);
        debounceHandler.removeCallbacksAndMessages(null);
    }

    public void increase() {
        Integer id = selectedId.getValue();
        if (id == null) return;
        executor.execute(() -> repo.increase(id));
    }

    public void decrease() {
        Integer id = selectedId.getValue();
        if (id == null) return;
        executor.execute(() -> {
            if (!repo.decrease(id)) {
                message.postValue("Quantity can't go below zero");
            }
        });
    }

    public void add(String name, String partNumberText, String quantityText, String location) {

        if (!session.isSupervisor()) {
            message.setValue("Only supervisors can add parts");
            return;
        }

        String partNumber = validator.normalizePartNumber(partNumberText);
        Integer quantity = validator.parseQuantity(quantityText);

        if (!validator.isValidName(name)) {
            message.setValue("Enter an item name (up to " + InputValidator.MAX_NAME_LENGTH + " characters)");
            return;
        }
        if (!validator.isValidPartNumber(partNumber)) {
            message.setValue("Part number must be 3-20 letters, numbers, or dashes");
            return;
        }
        if (quantity == null) {
            message.setValue("Quantity must be a whole number from 0 to " + InputValidator.MAX_QUANTITY);
            return;
        }
        if (!validator.isValidLocation(location)) {
            message.setValue("Enter a location (up to " + InputValidator.MAX_LOCATION_LENGTH + " characters)");
            return;
        }

        executor.execute(() -> {
            if (repo.findByPartNumber(partNumber) != null) {
                message.postValue("Part number " + partNumber + " is already in use");
                return;
            }
            try {
                long newId = repo.insert(new ItemDB(partNumber, name.trim(), quantity, location.trim()));
                selectedId.postValue((int) newId);
                message.postValue("Part added");
            } catch (SQLiteConstraintException e) {
                message.postValue("Part number " + partNumber + " is already in use");
            }
        });
    }

    public void remove() {
        Integer id = selectedId.getValue();

        if (!session.isSupervisor()) {
            message.setValue("Only supervisors can remove parts");
            return;
        }

        if (id == null) return;
        executor.execute(() -> {
            repo.deactivate(id);
            selectedId.postValue(null);
            message.postValue("Part removed");
        });
    }

    public static final ViewModelProvider.Factory FACTORY = new ViewModelProvider.Factory() {
        @NonNull
        @Override
        @SuppressWarnings("unchecked")
        public <T extends ViewModel> T create(@NonNull Class<T> modelClass,
                                              @NonNull CreationExtras extras) {
            InventoryApp app = (InventoryApp) extras.get(ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY);

            return (T) new ManagePartViewModel(app.partRepository, app.inputValidator, app.sessionManager, app.ioExecutor);
        }
    };
}