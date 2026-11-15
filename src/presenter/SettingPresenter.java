package presenter;

import view.SettingPanel;

public class SettingPresenter {
    private SettingPanel view;

    public SettingPresenter(SettingPanel view) {
        this.view = view;
        view.setPresenter(this);
    }
}
