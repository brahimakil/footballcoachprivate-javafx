package com.example.util;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

public class SearchableComboBox<T> {
    private ComboBox<T> comboBox;
    private ObservableList<T> originalItems;
    private Function<T, String> searchFunction;
    private TextField editor;
    private boolean isProcessing = false;

    public SearchableComboBox(ComboBox<T> comboBox, Function<T, String> searchFunction) {
        this.comboBox = comboBox;
        this.searchFunction = searchFunction;
        this.originalItems = FXCollections.observableArrayList();
        
        setupSearchableComboBox();
    }

    private void setupSearchableComboBox() {
        // Make ComboBox editable
        comboBox.setEditable(true);
        editor = comboBox.getEditor();
        
        // Disable automatic string conversion to prevent conflicts
        comboBox.setConverter(new javafx.util.StringConverter<T>() {
            @Override
            public String toString(T object) {
                return object == null ? "" : searchFunction.apply(object);
            }

            @Override
            public T fromString(String string) {
                // Never convert strings back to objects automatically
                return null;
            }
        });
        
        // Use a very simple text change listener that defers processing
        editor.textProperty().addListener((observable, oldValue, newValue) -> {
            if (isProcessing) return;
            
            // Defer the processing to avoid conflicts with JavaFX's text handling
            Platform.runLater(() -> {
                if (!isProcessing) {
                    handleTextChange(newValue);
                }
            });
        });

        // Simple key handling
        editor.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.DOWN && !comboBox.isShowing()) {
                comboBox.show();
                event.consume();
            } else if (event.getCode() == KeyCode.ESCAPE) {
                comboBox.hide();
                event.consume();
            }
        });

        // Handle selection
        comboBox.setOnAction(event -> {
            if (isProcessing) return;
            
            T selectedItem = comboBox.getSelectionModel().getSelectedItem();
            if (selectedItem != null) {
                handleSelection(selectedItem);
            }
        });
    }

    private void handleTextChange(String searchText) {
        if (isProcessing) return;
        
        isProcessing = true;
        try {
            if (searchText == null || searchText.trim().isEmpty()) {
                comboBox.setItems(originalItems);
            } else {
                List<T> filteredItems = originalItems.stream()
                    .filter(item -> searchFunction.apply(item)
                        .toLowerCase()
                        .contains(searchText.toLowerCase().trim()))
                    .collect(Collectors.toList());
                
                comboBox.setItems(FXCollections.observableArrayList(filteredItems));
            }
            
            // Show dropdown if not already showing and has items
            if (!comboBox.isShowing() && !comboBox.getItems().isEmpty()) {
                Platform.runLater(() -> comboBox.show());
            }
        } finally {
            isProcessing = false;
        }
    }

    private void handleSelection(T item) {
        isProcessing = true;
        try {
            comboBox.setValue(item);
            // Use Platform.runLater to safely set text
            Platform.runLater(() -> {
                try {
                    editor.setText(searchFunction.apply(item));
                    editor.end(); // Move cursor to end
                    comboBox.hide();
                } finally {
                    isProcessing = false;
                }
            });
        } catch (Exception e) {
            isProcessing = false;
            // If text setting fails, just continue
        }
    }

    public void setItems(List<T> items) {
        isProcessing = true;
        try {
            originalItems.clear();
            originalItems.addAll(items);
            comboBox.setItems(originalItems);
            comboBox.getSelectionModel().clearSelection();
            
            Platform.runLater(() -> {
                try {
                    editor.clear();
                } finally {
                    isProcessing = false;
                }
            });
        } catch (Exception e) {
            isProcessing = false;
        }
    }

    public T getValue() {
        return comboBox.getValue();
    }

    public void setValue(T value) {
        isProcessing = true;
        try {
            if (value != null) {
                comboBox.setValue(value);
                Platform.runLater(() -> {
                    try {
                        editor.setText(searchFunction.apply(value));
                        editor.end();
                    } finally {
                        isProcessing = false;
                    }
                });
            } else {
                comboBox.setValue(null);
                Platform.runLater(() -> {
                    try {
                        editor.clear();
                    } finally {
                        isProcessing = false;
                    }
                });
            }
        } catch (Exception e) {
            isProcessing = false;
        }
    }

    public ComboBox<T> getComboBox() {
        return comboBox;
    }

    public void setPromptText(String promptText) {
        comboBox.setPromptText(promptText);
    }

    public void clearSelection() {
        isProcessing = true;
        try {
            comboBox.getSelectionModel().clearSelection();
            comboBox.setValue(null);
            
            Platform.runLater(() -> {
                try {
                    editor.clear();
                } finally {
                    isProcessing = false;
                }
            });
        } catch (Exception e) {
            isProcessing = false;
        }
    }
}
