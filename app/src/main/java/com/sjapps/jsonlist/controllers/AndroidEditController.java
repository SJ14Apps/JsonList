package com.sjapps.jsonlist.controllers;

import static android.view.View.GONE;
import static android.view.View.INVISIBLE;
import static android.view.View.VISIBLE;

import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Toast;

import com.sj14apps.jsonlist.core.JsonFunctions;
import com.sj14apps.jsonlist.core.JsonNode;
import com.sj14apps.jsonlist.core.ListItem;
import com.sj14apps.jsonlist.core.controllers.EditController;
import com.sjapps.jsonlist.MainActivity;
import com.sjapps.jsonlist.R;
import com.sjapps.jsonlist.databinding.ActivityMainBinding;
import com.sjapps.jsonlist.databinding.AddItemBinding;
import com.sjapps.jsonlist.databinding.EditItemBinding;
import com.sjapps.library.customdialog.BasicDialog;
import com.sjapps.library.customdialog.CustomViewDialog;
import com.sjapps.library.customdialog.MessageDialog;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class AndroidEditController extends EditController {
    MainActivity activity;
    ActivityMainBinding binding;

    public AndroidEditController(MainActivity activity) {
        this.activity = activity;
        this.binding = activity.binding;
    }

    @Override
    public void editItem(int position, ListItem item) {

        EditItemBinding editItemBinding = EditItemBinding.inflate(LayoutInflater.from(activity));

        EditText nameTxt = editItemBinding.NameTxt;
        EditText valueTxt = editItemBinding.ValueTxt;

        CustomViewDialog dialog = new CustomViewDialog();

        editItem(item, new EditCallBack() {
            @Override
            public void rootNotAllowed() {
                MessageDialog dialog = new MessageDialog();
                dialog.Builder(activity, true)
                        .setTitle(activity.getString(R.string.editing_root_item_not_available))
                        .show();
            }

            @Override
            public void nameNull() {
                editItemBinding.nameLL.setVisibility(GONE);
            }

            @Override
            public void valueNull() {
                editItemBinding.valueLL.setVisibility(GONE);
            }

            @Override
            public void showName(String name) {
                nameTxt.setText(name);
            }

            @Override
            public void showValue(String value) {
                valueTxt.setText(value);
            }

            @Override
            public void showEditView(ConfirmEditCallBack callBack) {
                dialog.Builder(activity, true)
                        .dialogWithTwoButtons()
                        .setTitle(activity.getString(R.string.edit_item))
                        .addCustomView(editItemBinding.getRoot())
                        .onButtonClick(callBack::onConfirm)
                        .show();
                Objects.requireNonNull(dialog.dialog.getWindow()).setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            }

            @Override
            public void dismissEditView() {
                dialog.dismiss();
            }

            @Override
            public String newName() {
                return nameTxt.getText().toString();
            }

            @Override
            public String newValue() {
                return valueTxt.getText().toString();
            }


            @Override
            public boolean hasMultipleItemsInList() {
                return activity.adapter.itemCountInJSONList > 1;
            }

            @Override
            public void sameNameExist() {
                new MessageDialog().Builder(activity, true)
                        .setTitle(activity.getString(R.string.item_with_name_already_exists))
                        .onDismissListener(d -> dialog.show())
                        .show();
            }

            @Override
            public void update() {
                activity.adapter.notifyItemChanged(position);
                activity.updateFilterList(activity.data.getCurrentList());
            }
        });
    }

    @Override
    public void toggleEdit() {
        if (activity.adapter == null)
            return;

        isEditMode = !activity.adapter.isEditMode();

        if (isEditMode){
            activity.showBackBtn();
            activity.hideToolbar();
            binding.menuBtn.setVisibility(INVISIBLE);
            binding.splitViewBtn.setVisibility(INVISIBLE);
            binding.saveBtn.setVisibility(INVISIBLE);
        }
        else {
            binding.menuBtn.setVisibility(VISIBLE);
            binding.splitViewBtn.setVisibility(VISIBLE);
            activity.hideBackBtnIfNotNeeded();

            if (isEdited){
                activity.loadingStarted(activity.getString(R.string.applying_changes));
                isApplyingChanges = true;
                new Thread(() -> {
                    if (!activity.data.getRawData().equals("-1"))
                        activity.data.setRawData(JsonFunctions.convertToRawString(activity.data.getRootNode()));
                    activity.handler.post(()->{
                        activity.loadingFinished(true);
                        isEdited = false;
                        activity.rawJsonView.isRawJsonLoaded = false;
                        activity.unsavedChanges = true;
                        isApplyingChanges = false;
                        binding.saveBtn.setVisibility(VISIBLE);
                        if (activity.rawJsonView.showJson){
                            activity.rawJsonView.ShowJSON();
                        }
                        activity.showToolbar();
                    });
                }).start();

            }else if (activity.unsavedChanges)
                binding.saveBtn.setVisibility(VISIBLE);
        }

        int oldCount = activity.adapter.getItemCount();
        activity.adapter.setEditMode(isEditMode);
        int newCount = activity.adapter.getItemCount();

        int changed = Math.min(oldCount, newCount);
        if (changed > 0) {
            activity.adapter.notifyItemRangeChanged(0, changed);
        }
        if (newCount > oldCount) {
            activity.adapter.notifyItemRangeInserted(oldCount, newCount - oldCount);
        } else if (oldCount > newCount) {
            activity.adapter.notifyItemRangeRemoved(newCount, oldCount - newCount);
        }

        if (isEditMode) {
            binding.emptyListTxt.setVisibility(GONE);
        } else {
            binding.emptyListTxt.setVisibility(activity.adapter.getListCount() == 0 ? VISIBLE : GONE);
        }
        binding.messageLL.setVisibility(isEditMode ? VISIBLE: GONE);
    }

    @Override
    public void addItem() {
        addItem(activity.data.getCurrentNode());
    }

    public void addItem(JsonNode targetNode) {
        if (activity.adapter == null)
            return;

        AddItemBinding addItemBinding = AddItemBinding.inflate(LayoutInflater.from(activity));

        EditText nameTxt = addItemBinding.NameTxt;
        EditText valueTxt = addItemBinding.ValueTxt;

        CustomViewDialog dialog = new CustomViewDialog();

        addItem(targetNode, new AddCallBack() {
            @Override
            public void notAllowed() {
                new MessageDialog().Builder(activity, true)
                        .setTitle(activity.getString(R.string.adding_item_not_available))
                        .show();
            }

            @Override
            public void showAddView(boolean isArrayParent, List<ItemType> allowedTypes, ConfirmAddCallBack callBack) {
                ArrayList<CharSequence> typeLabels = new ArrayList<>();
                for (ItemType type : allowedTypes) {
                    typeLabels.add(getItemTypeLabel(type));
                }

                ArrayAdapter<CharSequence> typesAdapter = new ArrayAdapter<>(
                        activity,
                        android.R.layout.simple_spinner_item,
                        typeLabels
                );
                typesAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                addItemBinding.typeSpinner.setAdapter(typesAdapter);
                addItemBinding.typeSpinner.setEnabled(allowedTypes.size() > 1);

                addItemBinding.typeSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                        if (position >= 0 && position < allowedTypes.size()) {
                            updateAddDialogFields(addItemBinding, isArrayParent, allowedTypes.get(position));
                        }
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {
                    }
                });

                // Apply initial field visibility based on the first allowed type
                updateAddDialogFields(addItemBinding, isArrayParent, allowedTypes.get(0));

                dialog.Builder(activity, true)
                        .dialogWithTwoButtons()
                        .setTitle(activity.getString(R.string.add_item))
                        .setRightButtonText(activity.getString(R.string.add))
                        .addCustomView(addItemBinding.getRoot())
                        .onButtonClick(() -> {
                            int selectedIndex = addItemBinding.typeSpinner.getSelectedItemPosition();
                            if (selectedIndex < 0 || selectedIndex >= allowedTypes.size()) {
                                return;
                            }
                            ItemType selectedType = allowedTypes.get(selectedIndex);
                            callBack.onConfirm(
                                    selectedType,
                                    nameTxt.getText().toString(),
                                    valueTxt.getText().toString()
                            );
                        })
                        .show();
                Objects.requireNonNull(dialog.dialog.getWindow()).setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            }

            @Override
            public void dismissAddView() {
                dialog.dismiss();
            }

            @Override
            public void emptyName() {
                Toast.makeText(activity, R.string.empty_text_field, Toast.LENGTH_SHORT).show();
                nameTxt.requestFocus();
            }

            @Override
            public void sameNameExist() {
                dialog.dismiss();
                new MessageDialog().Builder(activity, true)
                        .setTitle(activity.getString(R.string.item_with_name_already_exists))
                        .onDismissListener(d -> {
                            dialog.show();
                            Objects.requireNonNull(dialog.dialog.getWindow()).setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
                        })
                        .show();
            }

            @Override
            public void typeNotAllowed() {
                Toast.makeText(activity, R.string.type_not_allowed, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void update() {
                binding.emptyListTxt.setVisibility(GONE);
                activity.adapter.updateList(activity.data.getCurrentList());
                activity.updateFilterList(activity.data.getCurrentList());
                if (targetNode == activity.data.getCurrentNode()) {
                    int targetPos = activity.adapter.getItemCount() - 1;
                    if (targetPos >= 0) {
                        if (activity.state != null && activity.state.isScrollAnimation()) {
                            binding.list.smoothScrollToPosition(targetPos);
                        } else {
                            binding.list.scrollToPosition(targetPos);
                        }
                    }
                }
            }
        });
    }

    private void updateAddDialogFields(AddItemBinding addItemBinding, boolean isArrayParent, ItemType selectedType) {
        if (isArrayParent) {
            boolean isObject = selectedType == ItemType.OBJECT;
            addItemBinding.objectInArrayHint.setVisibility(isObject ? VISIBLE : GONE);
            addItemBinding.nameLL.setVisibility(isObject ? VISIBLE : GONE);
            addItemBinding.valueLL.setVisibility(selectedType == ItemType.ARRAY ? GONE : VISIBLE);
        } else {
            addItemBinding.objectInArrayHint.setVisibility(GONE);
            addItemBinding.nameLL.setVisibility(VISIBLE);
            addItemBinding.valueLL.setVisibility(selectedType == ItemType.VALUE ? VISIBLE : GONE);
        }
    }

    private String getItemTypeLabel(ItemType type) {
        switch (type) {
            case OBJECT:
                return activity.getString(R.string.item_type_object);
            case ARRAY:
                return activity.getString(R.string.item_type_list);
            default:
                return activity.getString(R.string.item_type_value);
        }
    }

    @Override
    public void editAllItemsWithSameKey(String oldName, String name, ListItem item) {
        BasicDialog renameAllDialog = new BasicDialog();
        renameAllDialog.Builder(activity, true)
                .setTitle(activity.getString(R.string.rename_all))
                .setMessage(String.format(activity.getString(R.string.rename_all_s_key_with_s), oldName, name))
                .onButtonClick(() -> {
                    for (ListItem listItem : activity.adapter.getList()) {
                        if (listItem.getName() != null && listItem.getName().equals(oldName) && listItem != item) {
                            listItem.getJsonNode().setKey(name);
                            activity.adapter.notifyItemRangeChanged(0, activity.adapter.getItemCount());
                        }
                    }
                    renameAllDialog.dismiss();
                })
                .show();
    }
}
