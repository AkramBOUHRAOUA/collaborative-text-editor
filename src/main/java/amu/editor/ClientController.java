package amu.editor;

import javafx.fxml.FXML;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TextField;
import java.io.IOException;

public class ClientController {

    @FXML
    private ListView<String> listView;

    @FXML
    private TextField textField;

    @FXML
    private MenuItem deleteLineMenuItem;

    private NetworkClient networkClient;

    @FXML
    public void initialize() {
        networkClient = new NetworkClient(this);
        try {
            networkClient.connectViaDispatch("127.0.0.1", 7000);
            networkClient.getDocument();
        } catch (IOException e) {
            System.out.println("Erreur de connexion au serveur.");
        }

        listView.getSelectionModel().selectedItemProperty().addListener((obs, oldV, newV) -> {
            deleteLineMenuItem.setDisable(newV == null);
            if (newV != null) {
                textField.setText(newV);
            }
        });
    }

    @FXML
    private void handleAddLine() {
        int selectedIndex = listView.getSelectionModel().getSelectedIndex();
        int insertIndex = (selectedIndex == -1) ? listView.getItems().size() : selectedIndex + 1;
        networkClient.addLine(insertIndex, "(New Line)");
    }

    @FXML
    private void handleDeleteLine() {
        int selectedIndex = listView.getSelectionModel().getSelectedIndex();
        if (selectedIndex != -1) {
            networkClient.removeLine(selectedIndex);
        }
    }

    @FXML
    private void handleTextFieldUpdate() {
        int selectedIndex = listView.getSelectionModel().getSelectedIndex();
        if (selectedIndex != -1) {
            networkClient.modifyLine(selectedIndex, textField.getText());
        }
    }

    @FXML
    private void handleRefresh() {
        listView.getItems().clear();
        networkClient.getDocument();
    }

    public void processServerMessage(String message) {
        if (message.equals("DONE"))
            return;

        String[] parts = message.split(" ", 3);
        String command = parts[0];

        if (command.equals("LINE") && parts.length >= 2) {
            int index = Integer.parseInt(parts[1]);
            String text = parts.length == 3 ? parts[2] : "";
            if (index >= listView.getItems().size()) {
                listView.getItems().add(text);
            } else {
                listView.getItems().set(index, text);
            }
        } else if (command.equals("ADDL") && parts.length >= 2) {
            int index = Integer.parseInt(parts[1]);
            String text = parts.length == 3 ? parts[2] : "";
            listView.getItems().add(index, text);
        } else if (command.equals("MDFL") && parts.length >= 2) {
            int index = Integer.parseInt(parts[1]);
            String text = parts.length == 3 ? parts[2] : "";
            if (index < listView.getItems().size()) {
                listView.getItems().set(index, text);
            }
        } else if (command.equals("RMVL") && parts.length >= 2) {
            int index = Integer.parseInt(parts[1]);
            if (index < listView.getItems().size()) {
                listView.getItems().remove(index);
            }
        }
    }
}