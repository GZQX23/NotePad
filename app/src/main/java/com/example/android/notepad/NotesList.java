/*
 * Copyright (C) 2007 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.example.android.notepad;

import com.example.android.notepad.NotePad;

import android.app.ListActivity;
import android.content.ClipboardManager;
import android.content.ClipData;
import android.content.ComponentName;
import android.content.ContentUris;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.ContextMenu;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ContextMenu.ContextMenuInfo;
import android.view.inputmethod.EditorInfo;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.SimpleCursorAdapter;
import android.widget.Spinner;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.Locale;

//主界面Activity（笔记列表） 实现内容:

/*1.2 修改NotesList.java数据查询*/
public class NotesList extends ListActivity {

    // For logging and debugging
    private static final String TAG = "NotesList";

    // 3. 添加分类常量定义
    private static final String[] NOTE_CATEGORIES = {
            "未分类", "工作", "个人", "生活", "旅游"
    };

    /**
     * The columns needed by the cursor adapter
     */
    private static final String[] PROJECTION = new String[] {
            NotePad.Notes._ID, // 0
            NotePad.Notes.COLUMN_NAME_TITLE, // 1
            NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE,  // 1.2增加修改时间字段
            NotePad.Notes.COLUMN_NAME_CATEGORY // 3.新增分类字段
    };

    /** The index of the title column */
    private static final int COLUMN_INDEX_TITLE = 1;

    // 3. 添加成员变量
    private Spinner mCategoryFilterSpinner;
    private ArrayAdapter<String> mCategoryFilterAdapter;

    private Cursor mCursor; // 添加成员变量


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 2.2设置包含搜索框的主布局
        setContentView(R.layout.activity_notes_list);
        setDefaultKeyMode(DEFAULT_KEYS_SHORTCUT);

        // 3.初始化分类过滤下拉框
        initCategoryFilter();

        Intent intent = getIntent();

        if (intent.getData() == null) {
            intent.setData(NotePad.Notes.CONTENT_URI);
        }

        // 2.3添加搜索框监听
        EditText searchBox=(EditText) findViewById(R.id.search_box);
        if(searchBox!=null) {
            searchBox.setOnEditorActionListener(new TextView.OnEditorActionListener() {
                //监听软键盘右下角“动作键”的点击事件(定义在 TextView类内部的一个OnEditorActionListener接口)并重写onEditorAction() 方法。
                @Override
                public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {//onEditorAction(TextView v, int actionId, KeyEvent event)方法是Android开发中TextView类或其子类（如EditText）的一个回调方法，用于监听用户在软键盘上按下特定按键的事件。
                    if (actionId == EditorInfo.IME_ACTION_SEARCH ||(event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                        //当EditText控件设置为actionSearch后，软键盘的回车键会显示为放大镜图标，提示用户可以触发搜索操作
                        performSearch(v.getText().toString());
                        return true;
                    }
                    return false;
                }
            });

        }

        mCursor = getContentResolver().query(
                getIntent().getData(),
                PROJECTION,
                null,
                null,
                NotePad.Notes.DEFAULT_SORT_ORDER
        );

        // The names of the cursor columns to display in the view, initialized to the title column
        String[] dataColumns = {
                NotePad.Notes.COLUMN_NAME_TITLE,
                NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE  // 1.2时间戳字段
        } ;

        int[] viewIDs = {
                android.R.id.text1,
                R.id.timestamp  // 1.2对应布局中的时间戳TextView
        };

        // 1.2使用自定义适配器替代原来的SimpleCursorAdapter
        TimeFormatCursorAdapter adapter = new TimeFormatCursorAdapter(
                this, R.layout.noteslist_item, mCursor, dataColumns, viewIDs);
        setListAdapter(adapter);

        setListAdapter(adapter);
    }

    // 2. 在onCreate中初始化分类过滤下拉框
    private void initCategoryFilter() {
        mCategoryFilterSpinner = (Spinner) findViewById(R.id.category_filter);

        // 添加"所有分类"选项
        String[] allCategories = new String[NOTE_CATEGORIES.length + 1];
        allCategories[0] = "所有分类";
        System.arraycopy(NOTE_CATEGORIES, 0, allCategories, 1, NOTE_CATEGORIES.length);

        mCategoryFilterAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, allCategories);
        mCategoryFilterAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        mCategoryFilterSpinner.setAdapter(mCategoryFilterAdapter);

        // 设置分类过滤监听器
        mCategoryFilterSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                applyCategoryFilter(position);//分类过滤逻辑
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    // 3. 实现分类过滤方法
    private void applyCategoryFilter(int position) {
        if (position == 0) {
            // 显示所有分类
            refreshList(null);
        } else {
            // 显示指定分类
            String selectedCategory = NOTE_CATEGORIES[position - 1];
            String selection = NotePad.Notes.COLUMN_NAME_CATEGORY + " = ?";
            String[] selectionArgs = new String[] { selectedCategory };
            refreshList(selection, selectionArgs);
        }
    }

    /**
     * Called when the user clicks the device's Menu button the first time for
     * this Activity. Android passes in a Menu object that is populated with items.
     *
     * Sets up a menu that provides the Insert option plus a list of alternative actions for
     * this Activity. Other applications that want to handle notes can "register" themselves in
     * Android by providing an intent filter that includes the category ALTERNATIVE and the
     * mimeTYpe NotePad.Notes.CONTENT_TYPE. If they do this, the code in onCreateOptionsMenu()
     * will add the Activity that contains the intent filter to its list of options. In effect,
     * the menu will offer the user other applications that can handle notes.
     * @param menu A Menu object, to which menu items should be added.
     * @return True, always. The menu should be displayed.
     */
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        // Inflate menu from XML resource
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.list_options_menu, menu);

        // Generate any additional actions that can be performed on the
        // overall list.  In a normal install, there are no additional
        // actions found here, but this allows other applications to extend
        // our menu with their own actions.
        Intent intent = new Intent(null, getIntent().getData());
        intent.addCategory(Intent.CATEGORY_ALTERNATIVE);
        menu.addIntentOptions(Menu.CATEGORY_ALTERNATIVE, 0, 0,
                new ComponentName(this, NotesList.class), null, intent, 0, null);

        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        super.onPrepareOptionsMenu(menu);

        // The paste menu item is enabled if there is data on the clipboard.
        ClipboardManager clipboard = (ClipboardManager)
                getSystemService(Context.CLIPBOARD_SERVICE);


        MenuItem mPasteItem = menu.findItem(R.id.menu_paste);

        // If the clipboard contains an item, enables the Paste option on the menu.
        if (clipboard.hasPrimaryClip()) {
            mPasteItem.setEnabled(true);
        } else {
            // If the clipboard is empty, disables the menu's Paste option.
            mPasteItem.setEnabled(false);
        }

        // Gets the number of notes currently being displayed.
        final boolean haveItems = getListAdapter().getCount() > 0;

        // If there are any notes in the list (which implies that one of
        // them is selected), then we need to generate the actions that
        // can be performed on the current selection.  This will be a combination
        // of our own specific actions along with any extensions that can be
        // found.
        if (haveItems) {

            // This is the selected item.
            Uri uri = ContentUris.withAppendedId(getIntent().getData(), getSelectedItemId());

            // Creates an array of Intents with one element. This will be used to send an Intent
            // based on the selected menu item.
            Intent[] specifics = new Intent[1];

            // Sets the Intent in the array to be an EDIT action on the URI of the selected note.
            specifics[0] = new Intent(Intent.ACTION_EDIT, uri);

            // Creates an array of menu items with one element. This will contain the EDIT option.
            MenuItem[] items = new MenuItem[1];

            // Creates an Intent with no specific action, using the URI of the selected note.
            Intent intent = new Intent(null, uri);

            /* Adds the category ALTERNATIVE to the Intent, with the note ID URI as its
             * data. This prepares the Intent as a place to group alternative options in the
             * menu.
             */
            intent.addCategory(Intent.CATEGORY_ALTERNATIVE);

            /*
             * Add alternatives to the menu
             */
            menu.addIntentOptions(
                Menu.CATEGORY_ALTERNATIVE,  // Add the Intents as options in the alternatives group.
                Menu.NONE,                  // A unique item ID is not required.
                Menu.NONE,                  // The alternatives don't need to be in order.
                null,                       // The caller's name is not excluded from the group.
                specifics,                  // These specific options must appear first.
                intent,                     // These Intent objects map to the options in specifics.
                Menu.NONE,                  // No flags are required.
                items                       // The menu items generated from the specifics-to-
                                            // Intents mapping
            );
                // If the Edit menu item exists, adds shortcuts for it.
                if (items[0] != null) {

                    // Sets the Edit menu item shortcut to numeric "1", letter "e"
                    items[0].setShortcut('1', 'e');
                }
            } else {
                // If the list is empty, removes any existing alternative actions from the menu
                menu.removeGroup(Menu.CATEGORY_ALTERNATIVE);
            }

        // Displays the menu
        return true;
    }


    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.menu_add) {

            startActivity(new Intent(Intent.ACTION_INSERT, getIntent().getData()));
            return true;
        } else if (item.getItemId() == R.id.menu_paste) {

            startActivity(new Intent(Intent.ACTION_PASTE, getIntent().getData()));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    /**
     * This method is called when the user context-clicks a note in the list. NotesList registers
     * itself as the handler for context menus in its ListView (this is done in onCreate()).
     *
     * The only available options are COPY and DELETE.
     *
     * Context-click is equivalent to long-press.
     *
     * @param menu A ContexMenu object to which items should be added.
     * @param view The View for which the context menu is being constructed.
     * @param menuInfo Data associated with view.
     * @throws ClassCastException
     */
    @Override
    public void onCreateContextMenu(ContextMenu menu, View view, ContextMenuInfo menuInfo) {

        AdapterView.AdapterContextMenuInfo info;
        try {
            info = (AdapterView.AdapterContextMenuInfo) menuInfo;
        } catch (ClassCastException e) {
            Log.e(TAG, "bad menuInfo", e);
            return;
        }

        Cursor cursor = (Cursor) getListAdapter().getItem(info.position);
        if (cursor == null) {
            return;
        }

        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.list_context_menu, menu);

        menu.setHeaderTitle(cursor.getString(COLUMN_INDEX_TITLE));

        Intent intent = new Intent(null, Uri.withAppendedPath(getIntent().getData(), 
                                        Integer.toString((int) info.id) ));
        intent.addCategory(Intent.CATEGORY_ALTERNATIVE);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        menu.addIntentOptions(Menu.CATEGORY_ALTERNATIVE, 0, 0,
                new ComponentName(this, NotesList.class), null, intent, 0, null);
    }

    @Override
    public boolean onContextItemSelected(MenuItem item) {
        // The data from the menu item.
        AdapterView.AdapterContextMenuInfo info;

        try {
            // Casts the data object in the item into the type for AdapterView objects.
            info = (AdapterView.AdapterContextMenuInfo) item.getMenuInfo();
        } catch (ClassCastException e) {

            // If the object can't be cast, logs an error
            Log.e(TAG, "bad menuInfo", e);

            // Triggers default processing of the menu item.
            return false;
        }
        // Appends the selected note's ID to the URI sent with the incoming Intent.
        Uri noteUri = ContentUris.withAppendedId(getIntent().getData(), info.id);


        int id = item.getItemId();
        if (id == R.id.context_open) {

            startActivity(new Intent(Intent.ACTION_EDIT, noteUri));
            return true;
        } else if (id == R.id.context_copy) { //BEGIN_INCLUDE(copy)
            // Gets a handle to the clipboard service.
            ClipboardManager clipboard = (ClipboardManager)
                    getSystemService(Context.CLIPBOARD_SERVICE);

            // Copies the notes URI to the clipboard. In effect, this copies the note itself
            clipboard.setPrimaryClip(ClipData.newUri(   // new clipboard item holding a URI
                    getContentResolver(),               // resolver to retrieve URI info
                    "Note",                             // label for the clip
                    noteUri));                          // the URI

            // Returns to the caller and skips further processing.
            return true;
            //END_INCLUDE(copy)
        } else if (id == R.id.context_delete) {

            getContentResolver().delete(
                    noteUri,  // The URI of the provider
                    null,     // No where clause is needed, since only a single note ID is being
                    // passed in.
                    null      // No where clause is used, so no where arguments are needed.
            );

            // Returns to the caller and skips further processing.
            return true;
        }
        return super.onContextItemSelected(item);
    }


    @Override
    protected void onListItemClick(ListView l, View v, int position, long id) {

        // Constructs a new URI from the incoming URI and the row ID
        Uri uri = ContentUris.withAppendedId(getIntent().getData(), id);

        // Gets the action from the incoming Intent
        String action = getIntent().getAction();

        // Handles requests for note data
        if (Intent.ACTION_PICK.equals(action) || Intent.ACTION_GET_CONTENT.equals(action)) {

            // Sets the result to return to the component that called this Activity. The
            // result contains the new URI
            setResult(RESULT_OK, new Intent().setData(uri));
        } else {

            // Sends out an Intent to start an Activity that can handle ACTION_EDIT. The
            // Intent's data is the note ID URI. The effect is to call NoteEdit.
            startActivity(new Intent(Intent.ACTION_EDIT, uri));
        }
    }

    /**1.2
     * 自定义时间格式化适配器
     * 继承 SimpleCursorAdapter 并重写时间显示逻辑
     */
    private class TimeFormatCursorAdapter extends SimpleCursorAdapter {

        public TimeFormatCursorAdapter(Context context, int layout, Cursor c,
                                       String[] from, int[] to) {
            super(context, layout, c, from, to);
        }

        @Override
        public void setViewText(TextView v, String text) {
            // 如果是时间戳 TextView，进行格式化处理
            if (v.getId() == R.id.timestamp) {
                try {
                    long timestamp = Long.parseLong(text);
                    text = formatTimestamp(timestamp+ 8 * 60 * 60 * 1000L);
                } catch (NumberFormatException e) {
                    // 如果时间戳格式错误，显示默认文本
                    text = "时间格式错误";
                }
            }
            super.setViewText(v, text);
        }

        @Override
        public void bindView(View view, Context context, Cursor cursor) {
            super.bindView(view, context, cursor);

            // 额外的视图绑定逻辑（可选）
            TextView timestampView =(TextView)view.findViewById(R.id.timestamp);
            if (timestampView != null) {
                // 设置时间戳文本样式
                timestampView.setTextColor(Color.GRAY);
                timestampView.setTextSize(12);
            }
        }
    }

    /**
     * 1.2将时间戳格式化为易读的日期时间字符串
     */
    private String formatTimestamp(Long timestamp) {
        if (timestamp == null) return "";
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
        return sdf.format(new Date(timestamp));
    }

    //2.3执行搜索查询，根据关键词筛选笔记标题和内容
    private void performSearch(String query) {
        if(TextUtils.isEmpty(query)){// 如果搜索框为空，显示所有笔记
            refreshList(null);
        }else{// 构建搜索条件：标题或内容包含搜索词
            String selection=NotePad.Notes.COLUMN_NAME_TITLE+ " LIKE ? OR " +
                    NotePad.Notes.COLUMN_NAME_NOTE + " LIKE ?";

            String[] Args = new String[] {
                    "%" + query + "%",
                    "%" + query + "%"
            };

            refreshList(selection, Args);
        }
    }

    //2.4刷新列表显示
    private void refreshList(String selection) {//用于显示所有笔记
        refreshList(selection, null);
    }

    private void refreshList(String selection, String[] Args) {
        Log.d("SEARCH", "Query URI: " + getIntent().getData());
        Log.d("SEARCH", "selection: " + selection);
        Log.d("SEARCH", "Args: " + Arrays.toString(Args));
        Cursor newCursor = getContentResolver().query( //  执行查询操作
                getIntent().getData(),// 目标URI（通常指向某个ContentProvid
                PROJECTION,// 要返回的列名数组
                selection,// WHERE条件语句
                Args,// 填充占位符的具体值
                NotePad.Notes.DEFAULT_SORT_ORDER// 排序方式
        );

        TimeFormatCursorAdapter adapter = (TimeFormatCursorAdapter) getListAdapter();//更新适配器数据
        adapter.changeCursor(newCursor);
        adapter.notifyDataSetChanged(); // 添加数据更新通知
    }


}
