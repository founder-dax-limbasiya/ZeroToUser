package com.zerotousers.growth;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    private static final int BG = Color.rgb(246, 247, 251);
    private static final int CARD = Color.WHITE;
    private static final int INK = Color.rgb(25, 29, 45);
    private static final int MUTED = Color.rgb(111, 119, 139);
    private static final int PURPLE = Color.rgb(87, 82, 211);
    private static final int PALE = Color.rgb(239, 238, 255);
    private static final int LINE = Color.rgb(231, 233, 241);
    private static final int EXPORT_REQUEST = 712;

    private Db db;
    private long businessId = -1;
    private String businessName = "No workspace";
    private String businessNiche = "";
    private String tab = "Home";
    private LinearLayout root, body, activeCard;
    private EditText discoverySearch;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        db = new Db(this);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(Color.WHITE);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        selectSavedBusiness();
        render();
    }

    @Override protected void onDestroy() {
        if (db != null) db.close();
        super.onDestroy();
    }

    private void selectSavedBusiness() {
        long saved = getPreferences(0).getLong("business_id", -1);
        Cursor c = db.listBusinesses();
        boolean found = false;
        while (c.moveToNext()) {
            long id = c.getLong(c.getColumnIndexOrThrow("id"));
            if (id == saved) {
                setActiveBusiness(c); found = true; break;
            }
        }
        if (!found && c.moveToFirst()) {
            setActiveBusiness(c);
            getPreferences(0).edit().putLong("business_id", businessId).apply();
        }
        c.close();
    }

    private void setActiveBusiness(Cursor c) {
        businessId = c.getLong(c.getColumnIndexOrThrow("id"));
        businessName = safe(c.getString(c.getColumnIndexOrThrow("name")));
        businessNiche = safe(c.getString(c.getColumnIndexOrThrow("niche")));
    }

    private void render() {
        activeCard = null;
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(dp(20), dp(15), dp(20), dp(8));
        header.setBackgroundColor(BG);

        LinearLayout brandRow = new LinearLayout(this);
        brandRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand = text("zero", 25, INK, true);
        TextView brand2 = text("to", 25, PURPLE, true);
        TextView brand3 = text("users", 25, INK, true);
        brandRow.addView(brand); brandRow.addView(brand2); brandRow.addView(brand3);
        View spacer = new View(this);
        brandRow.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1));
        TextView free = text("FREE · NO AI", 10, PURPLE, true);
        free.setPadding(dp(10), dp(7), dp(10), dp(7));
        free.setBackground(round(PALE, 30));
        brandRow.addView(free);
        header.addView(brandRow);

        TextView subtitle = text("A practical growth desk for small businesses", 12, MUTED, false);
        subtitle.setPadding(0, dp(1), 0, dp(12));
        header.addView(subtitle);

        Button businessButton = button("▦   " + businessName + "   ▾", false);
        businessButton.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        businessButton.setOnClickListener(v -> chooseBusiness());
        header.addView(businessButton);
        root.addView(header);

        HorizontalScrollView navScroll = new HorizontalScrollView(this);
        navScroll.setHorizontalScrollBarEnabled(false);
        navScroll.setFillViewport(false);
        LinearLayout nav = new LinearLayout(this);
        nav.setPadding(dp(14), dp(5), dp(14), dp(9));
        nav.setOrientation(LinearLayout.HORIZONTAL);
        String[] tabs = {"Home", "Discover", "Content", "Inbox", "Leads", "Tools"};
        for (String name : tabs) {
            Button b = button(name, tab.equals(name));
            b.setTextSize(12);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, dp(40));
            p.setMargins(dp(3), 0, dp(5), 0);
            nav.addView(b, p);
            b.setOnClickListener(v -> {
                if (businessId < 0) { toast("Create a business workspace first"); return; }
                tab = name; render();
            });
        }
        navScroll.addView(nav);
        root.addView(navScroll);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(18), dp(7), dp(18), dp(30));
        scroll.addView(body);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        if (businessId < 0) showFirstRun(); else showTab();
        setContentView(root);
    }

    private void showTab() {
        switch (tab) {
            case "Discover": showDiscover(); break;
            case "Content": showContent(); break;
            case "Inbox": showInbox(); break;
            case "Leads": showLeads(); break;
            case "Tools": showTools(); break;
            default: showHome(); break;
        }
    }

    private void showFirstRun() {
        sectionTitle(body, "Your growth workspace starts here");
        card(body);
        title(body, "One business at a time");
        paragraph(body, "Create a workspace for each brand. Content, leads, research notes, social profile lists and follow-ups stay separated on this phone.");
        addButton(body, "+  Create your first workspace", true, this::showAddBusiness);
        smallNote(body, "No account signup, paid backend or AI service is required for the local tools.");
    }

    private void showHome() {
        sectionTitle(body, "Good work starts with finding a real problem.");
        paragraph(body, businessNiche.isEmpty() ? "Your current workspace: " + businessName : businessName + " · " + businessNiche);

        LinearLayout stats = new LinearLayout(this);
        stats.setOrientation(LinearLayout.HORIZONTAL);
        stat(stats, "IDEAS", db.count("insights", businessId));
        stat(stats, "POSTS", db.count("posts", businessId));
        stat(stats, "LEADS", db.count("leads", businessId));
        stat(stats, "FOLLOW-UPS", db.countOpenInbox(businessId));
        body.addView(stats, matchWrap());

        sectionTitle(body, "Quick actions");
        addButton(body, "+  Capture a customer problem", true, this::showAddInsight);
        addButton(body, "+  Plan a piece of content", false, this::showAddPost);
        addButton(body, "+  Save a potential customer", false, this::showAddLead);
        addButton(body, "+  Log a DM or comment", false, this::showAddInbox);

        sectionTitle(body, "Your next growth actions");
        Cursor tasks = db.list("growth_tasks", businessId);
        int shown = 0;
        while (tasks.moveToNext() && shown < 3) {
            if (tasks.getInt(tasks.getColumnIndexOrThrow("done")) == 0) {
                shown++;
                card(body);
                label(body, safe(tasks.getString(tasks.getColumnIndexOrThrow("category"))));
                title(body, tasks.getString(tasks.getColumnIndexOrThrow("title")));
                String detail = safe(tasks.getString(tasks.getColumnIndexOrThrow("detail")));
                if (!detail.isEmpty()) paragraph(body, detail);
            }
        }
        tasks.close();
        if (shown == 0) emptyHint("No open actions", "Open Tools and add a small, measurable growth task for this week.");
        addButton(body, "Open growth checklist", false, () -> { tab = "Tools"; render(); });

        sectionTitle(body, "Workspace health");
        card(body);
        title(body, "Everything belongs to " + businessName);
        paragraph(body, "Each saved record is linked to this workspace ID. Switch businesses from the selector above to work in a different brand's separate space.");
        smallNote(body, "All records are stored on this device. Uninstalling the app or clearing its data removes local records unless you export them first.");
    }

    private void showDiscover() {
        sectionTitle(body, "Find people who already have the problem");
        paragraph(body, "Search public conversations and communities. ZeroToUsers does not scrape sites or collect data automatically—open a source, research respectfully and save useful findings here.");
        discoverySearch = field("What problem, niche or customer are you researching?");
        if (!businessNiche.isEmpty()) discoverySearch.setText(businessNiche + " problems");
        body.addView(discoverySearch);
        sectionTitle(body, "Search the open web");
        addSearchButton("Google", "https://www.google.com/search?q=", " problems people face");
        addSearchButton("Reddit discussions", "https://www.reddit.com/search/?q=", " problem");
        addSearchButton("YouTube", "https://www.youtube.com/results?search_query=", " review");
        addSearchButton("Quora", "https://www.google.com/search?q=site%3Aquora.com+", " problem");
        addSearchButton("LinkedIn", "https://www.linkedin.com/search/results/content/?keywords=", " looking for");
        addSearchButton("Product Hunt", "https://www.google.com/search?q=site%3Aproducthunt.com+", " alternative");

        sectionTitle(body, "Research prompts");
        promptCard("Pain points", "What is the most frustrating part of [task]?", "Find repeated complaints, not one-off opinions.");
        promptCard("Workarounds", "How are people solving [problem] today?", "Existing workarounds reveal willingness to spend time or money.");
        promptCard("Buying intent", "Can anyone recommend a tool for [job]?", "Prioritise people actively asking for solutions.");
        promptCard("Competitor gaps", "What do you dislike about [product]?", "Look for patterns across multiple users before deciding.");

        sectionTitle(body, "Save a customer insight");
        addButton(body, "+  Record a problem or request", true, this::showAddInsight);
        Cursor c = db.list("insights", businessId); boolean any = false;
        while (c.moveToNext()) {
            any = true;
            long id = c.getLong(c.getColumnIndexOrThrow("id"));
            card(body);
            label(body, safe(c.getString(c.getColumnIndexOrThrow("source"))));
            title(body, c.getString(c.getColumnIndexOrThrow("topic")));
            paragraph(body, c.getString(c.getColumnIndexOrThrow("problem")));
            String notes = safe(c.getString(c.getColumnIndexOrThrow("notes")));
            if (!notes.isEmpty()) smallNote(body, notes);
            Button del = button("Delete insight", false); body.addView(del);
            del.setOnClickListener(v -> { db.deleteRow("insights", id, businessId); render(); });
        }
        c.close();
        if (!any) emptyHint("No research saved yet", "Capture a useful quote, recurring complaint or unmet need from a public source.");
    }

    private void addSearchButton(String title, String baseUrl, String suffix) {
        addButton(body, "Search " + title + "  ↗", false, () -> {
            String q = discoverySearch == null ? "" : discoverySearch.getText().toString().trim();
            if (q.isEmpty()) q = businessNiche;
            if (q.isEmpty()) { toast("Enter a topic to search"); return; }
            openUrl(baseUrl + Uri.encode(q + suffix));
        });
    }

    private void promptCard(String heading, String prompt, String note) {
        card(body); title(body, heading); paragraph(body, prompt); smallNote(body, note);
        Button copy = button("Copy prompt", false); body.addView(copy); copy.setOnClickListener(v -> copyText(prompt.replace("[task]", businessNiche).replace("[problem]", businessNiche).replace("[product]", businessName)));
    }

    private void showContent() {
        sectionTitle(body, "Content studio");
        paragraph(body, "Plan posts by business and share them to an installed social app when ready. Scheduling here is a planning reminder, not a background publisher.");
        addButton(body, "+  Create post draft", true, this::showAddPost);
        Cursor c = db.list("posts", businessId); boolean any = false;
        while (c.moveToNext()) {
            any = true;
            long id = c.getLong(c.getColumnIndexOrThrow("id"));
            String name = c.getString(c.getColumnIndexOrThrow("title"));
            String copy = safe(c.getString(c.getColumnIndexOrThrow("body")));
            String platform = safe(c.getString(c.getColumnIndexOrThrow("platform")));
            String when = safe(c.getString(c.getColumnIndexOrThrow("publish_at")));
            String status = c.getString(c.getColumnIndexOrThrow("status"));
            card(body);
            label(body, (platform.isEmpty() ? "ANY CHANNEL" : platform.toUpperCase()) + "  ·  " + status.toUpperCase());
            title(body, name);
            if (!when.isEmpty()) smallNote(body, "Planned for: " + when);
            if (!copy.isEmpty()) paragraph(body, copy);
            LinearLayout actions = new LinearLayout(this);
            actions.setOrientation(LinearLayout.HORIZONTAL);
            Button share = button("Share draft", true);
            actions.addView(share, new LinearLayout.LayoutParams(0, dp(43), 1));
            share.setOnClickListener(v -> shareText((name + "\n\n" + copy).trim()));
            Button next = button(status.equals("Shared") ? "Reopen" : "Mark shared", false);
            LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(0, dp(43), 1); np.setMargins(dp(7), 0, 0, 0);
            actions.addView(next, np);
            next.setOnClickListener(v -> { db.setStatus("posts", id, businessId, status.equals("Shared") ? "Draft" : "Shared"); render(); });
            body.addView(actions);
            Button del = button("Delete draft", false); body.addView(del);
            del.setOnClickListener(v -> confirmDelete("Delete this draft?", () -> { db.deleteRow("posts", id, businessId); render(); }));
        }
        c.close();
        if (!any) emptyHint("Your content calendar is empty", "Write one useful post answering a real customer question.");
    }

    private void showInbox() {
        sectionTitle(body, "Conversation tracker");
        paragraph(body, "Keep a simple follow-up queue for DMs, comments and enquiries. This is a manual log—not a live social inbox or auto-reply connection.");
        addButton(body, "+  Log a conversation", true, this::showAddInbox);
        Cursor c = db.list("inbox_notes", businessId); boolean any = false;
        while (c.moveToNext()) {
            any = true;
            long id = c.getLong(c.getColumnIndexOrThrow("id"));
            String person = safe(c.getString(c.getColumnIndexOrThrow("person")));
            String message = c.getString(c.getColumnIndexOrThrow("message"));
            String platform = safe(c.getString(c.getColumnIndexOrThrow("platform")));
            String kind = c.getString(c.getColumnIndexOrThrow("kind"));
            String status = c.getString(c.getColumnIndexOrThrow("status"));
            card(body);
            label(body, platform + "  ·  " + kind + "  ·  " + status.toUpperCase());
            title(body, person.isEmpty() ? "Unknown contact" : person);
            paragraph(body, message);
            LinearLayout actions = new LinearLayout(this);
            Button handled = button(status.equals("Handled") ? "Reopen" : "Mark handled", true);
            actions.addView(handled, new LinearLayout.LayoutParams(0, dp(42), 1));
            handled.setOnClickListener(v -> { db.setStatus("inbox_notes", id, businessId, status.equals("Handled") ? "Open" : "Handled"); render(); });
            Button copy = button("Copy", false);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(dp(90), dp(42)); cp.setMargins(dp(7), 0, 0, 0);
            actions.addView(copy, cp); copy.setOnClickListener(v -> copyText(message));
            body.addView(actions);
            Button del = button("Delete note", false); body.addView(del);
            del.setOnClickListener(v -> confirmDelete("Delete this conversation note?", () -> { db.deleteRow("inbox_notes", id, businessId); render(); }));
        }
        c.close();
        if (!any) emptyHint("No open conversations", "Log a message that needs a reply or follow-up.");

        sectionTitle(body, "Saved reply templates");
        addButton(body, "+  Save a reply template", false, this::showAddRule);
        Cursor r = db.list("reply_rules", businessId); boolean hasRules = false;
        while (r.moveToNext()) {
            hasRules = true;
            long id = r.getLong(r.getColumnIndexOrThrow("id"));
            card(body);
            label(body, "KEYWORD  ·  " + safe(r.getString(r.getColumnIndexOrThrow("channel"))));
            title(body, "When they mention: " + r.getString(r.getColumnIndexOrThrow("trigger_word")));
            String replyText = r.getString(r.getColumnIndexOrThrow("reply_text"));
            paragraph(body, replyText);
            Button copy = button("Copy reply", true); body.addView(copy);
            copy.setOnClickListener(v -> copyText(replyText));
            smallNote(body, "Template only. No automatic message is sent.");
            Button del = button("Delete template", false); body.addView(del);
            del.setOnClickListener(v -> { db.deleteRow("reply_rules", id, businessId); render(); });
        }
        r.close();
        if (!hasRules) smallNote(body, "Save reusable replies to answer common questions consistently.");
    }

    private void showLeads() {
        sectionTitle(body, "Leads & customer pipeline");
        paragraph(body, "Track every person who might need your product. Move them through the pipeline as you follow up.");
        addButton(body, "+  Add lead", true, this::showAddLead);
        EditText search = field("Search name, source or contact"); body.addView(search);
        Button searchButton = button("Filter leads", false); body.addView(searchButton);
        LinearLayout results = new LinearLayout(this); results.setOrientation(LinearLayout.VERTICAL); body.addView(results);
        Runnable refresh = () -> {
            results.removeAllViews();
            String q = search.getText().toString().trim().toLowerCase();
            Cursor c = db.list("leads", businessId); boolean any = false;
            while (c.moveToNext()) {
                long id = c.getLong(c.getColumnIndexOrThrow("id"));
                String name = c.getString(c.getColumnIndexOrThrow("name"));
                String contact = safe(c.getString(c.getColumnIndexOrThrow("contact")));
                String source = safe(c.getString(c.getColumnIndexOrThrow("source")));
                String stage = c.getString(c.getColumnIndexOrThrow("stage"));
                String notes = safe(c.getString(c.getColumnIndexOrThrow("notes")));
                String haystack = (name + " " + contact + " " + source + " " + notes).toLowerCase();
                if (!q.isEmpty() && !haystack.contains(q)) continue;
                any = true;
                card(results);
                label(results, stage.toUpperCase() + (source.isEmpty() ? "" : "  ·  " + source));
                title(results, name);
                if (!contact.isEmpty()) paragraph(results, contact);
                if (!notes.isEmpty()) smallNote(results, notes);
                LinearLayout actions = new LinearLayout(this);
                Button next = button(nextStage(stage), true);
                actions.addView(next, new LinearLayout.LayoutParams(0, dp(42), 1));
                next.setOnClickListener(v -> { db.setStatus("leads", id, businessId, nextStage(stage)); render(); });
                Button contactButton = button("Contact", false);
                LinearLayout.LayoutParams contactParams = new LinearLayout.LayoutParams(dp(92), dp(42)); contactParams.setMargins(dp(7), 0, 0, 0);
                actions.addView(contactButton, contactParams);
                contactButton.setOnClickListener(v -> contactLead(name, contact));
                results.addView(actions);
                LinearLayout row2 = new LinearLayout(this);
                Button remind = button("Remind tomorrow", false);
                row2.addView(remind, new LinearLayout.LayoutParams(0, dp(42), 1));
                remind.setOnClickListener(v -> scheduleLeadReminder(id, name));
                Button del = button("Delete lead", false);
                LinearLayout.LayoutParams delParams = new LinearLayout.LayoutParams(dp(112), dp(42)); delParams.setMargins(dp(7), 0, 0, 0);
                row2.addView(del, delParams);
                del.setOnClickListener(v -> confirmDelete("Delete this lead?", () -> { db.deleteRow("leads", id, businessId); render(); }));
                results.addView(row2);
            }
            c.close();
            if (!any) { card(results); title(results, q.isEmpty() ? "No leads saved" : "No matching leads"); paragraph(results, "Capture a person, source and next step to keep your pipeline useful."); }
        };
        searchButton.setOnClickListener(v -> refresh.run());
        refresh.run();
    }

    private void showTools() {
        sectionTitle(body, "Growth toolkit");
        paragraph(body, "Simple, free tools to run consistent outreach and keep the business organised. No AI services or paid APIs are used by these features.");

        sectionTitle(body, "Weekly growth checklist");
        addButton(body, "+  Add a growth action", true, this::showAddTask);
        addButton(body, "Load 7-Day Launch Playbook", false, this::loadStarterPlaybook);
        Cursor t = db.list("growth_tasks", businessId); boolean hasTasks = false;
        while (t.moveToNext()) {
            hasTasks = true;
            long id = t.getLong(t.getColumnIndexOrThrow("id"));
            String title = t.getString(t.getColumnIndexOrThrow("title"));
            String detail = safe(t.getString(t.getColumnIndexOrThrow("detail")));
            String category = safe(t.getString(t.getColumnIndexOrThrow("category")));
            String due = safe(t.getString(t.getColumnIndexOrThrow("due_date")));
            boolean done = t.getInt(t.getColumnIndexOrThrow("done")) == 1;
            card(body);
            label(body, category + (due.isEmpty() ? "" : "  ·  " + due));
            CheckBox check = new CheckBox(this); check.setText(title); check.setTextColor(INK); check.setTextSize(15); check.setTypeface(Typeface.DEFAULT, Typeface.BOLD); check.setChecked(done); body.addView(check);
            if (!detail.isEmpty()) paragraph(body, detail);
            check.setOnCheckedChangeListener((button, checked) -> { db.toggleTask(id, businessId, checked); render(); });
            Button del = button("Remove action", false); body.addView(del); del.setOnClickListener(v -> { db.deleteRow("growth_tasks", id, businessId); render(); });
        }
        t.close();
        if (!hasTasks) emptyHint("Make the next step obvious", "Add a small action such as speaking to five target customers or publishing one helpful post.");

        sectionTitle(body, "Social profile directory");
        card(body);
        title(body, businessName);
        paragraph(body, "Save the public profile names you use for this brand. These entries are labels only; they do not authorise access to social accounts.");
        addButton(body, "+  Add a social profile", false, this::showAddChannel);
        Cursor c = db.list("channels", businessId); boolean any = false;
        while (c.moveToNext()) {
            any = true;
            long id = c.getLong(c.getColumnIndexOrThrow("id"));
            card(body);
            label(body, c.getString(c.getColumnIndexOrThrow("platform")));
            title(body, c.getString(c.getColumnIndexOrThrow("handle")));
            String note = safe(c.getString(c.getColumnIndexOrThrow("note")));
            if (!note.isEmpty()) smallNote(body, note);
            Button del = button("Remove profile", false); body.addView(del);
            del.setOnClickListener(v -> { db.deleteRow("channels", id, businessId); render(); });
        }
        c.close();
        if (!any) smallNote(body, "No profiles saved for this workspace yet.");

        sectionTitle(body, "Reusable outreach scripts");
        promptCard("Helpful first message", "Hi [name], I noticed your post about [problem]. We are learning how people handle this today. Would you be open to sharing what has been hardest?", "Ask permission; do not send bulk or unsolicited spam.");
        promptCard("After a conversation", "Thanks for sharing that. I understood that [problem] is costing you [time/money/effort]. Did I get that right?", "Confirm the problem before pitching a solution.");
        promptCard("Customer feedback request", "Could you tell me one thing you would change about how you solve [task] today? Honest feedback is more useful than a compliment.", "Use responses to improve the offer, not to pressure people.");

        sectionTitle(body, "Your data");
        addButton(body, "Export this workspace as CSV", false, this::exportCsv);
        addButton(body, "Delete this business workspace", false, this::deleteActiveBusiness);
        card(body);
        title(body, "Local-first privacy");
        paragraph(body, "Workspace records stay in the app's private storage on this phone. There is no account login, cloud sync, remote analytics or AI provider connection in this build.");
        smallNote(body, "Export a CSV before uninstalling or clearing app data. CSV exports are plain text and should be stored securely.");

        sectionTitle(body, "Social automation status");
        card(body);
        title(body, "Not connected to social APIs");
        paragraph(body, "Auto-publishing, synced DMs/comments and automated replies are not active. They require each platform's official API, app registration, the correct permissions and sometimes an app review. This app will not use private endpoints or bypass platform rules.");
    }

    private void loadStarterPlaybook() {
        db.addTask(businessId, "Day 1: Talk to 5 target users", "Use Discover shortcuts to find 5 real complaints about the problem you solve.", "Discovery", "Day 1");
        db.addTask(businessId, "Day 2: Log 3 customer insights", "Write down the exact words people use to describe their pain point.", "Discovery", "Day 2");
        db.addTask(businessId, "Day 3: Draft 2 problem-first posts", "Share a helpful takeaway without pitching your link in the first sentence.", "Content", "Day 3");
        db.addTask(businessId, "Day 4: Publish & share 1 post", "Use the share button in Content to post to LinkedIn, Reddit, or X.", "Content", "Day 4");
        db.addTask(businessId, "Day 5: Add 5 warm leads", "Anyone who liked, commented, or asked a question goes into Leads.", "Outreach", "Day 5");
        db.addTask(businessId, "Day 6: Follow up with open leads", "Set a 'Remind tomorrow' alert on leads you messaged today.", "Outreach", "Day 6");
        db.addTask(businessId, "Day 7: Export CSV backup & review", "Export this workspace as CSV and note what brought the best replies.", "Review", "Day 7");

        db.addRule(businessId, "problem", "Hey [name], saw your post about [problem]. How are you handling that today?", "LinkedIn / Reddit");
        db.addRule(businessId, "pricing", "Happy to share details! We're still talking with early users — what's the #1 thing you'd want it to do?", "DM");
        db.addRule(businessId, "demo", "Awesome, I can walk you through it in 5 mins or send a quick screenshot. Which works better?", "DM / Email");

        db.addPost(businessId, "The mistake I made solving [problem]", "Hook: Most people try [common approach].\n\nWhat actually worked:\n1. ...\n2. ...\n3. ...\n\nQuestion: How do you handle this?", "LinkedIn / X", "Day 3", "Draft");
        db.addPost(businessId, "Ask: What's the hardest part of [task]?", "I'm researching [topic] for small teams.\n\nIf you could wave a magic wand and fix one annoyance, what would it be?", "Reddit / Quora", "Day 4", "Draft");

        toast("Added 7-day playbook, 3 reply templates & 2 post drafts!");
        render();
    }

    private void scheduleLeadReminder(long leadId, String name) {
        if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1001);
            toast("Allow notifications, then tap Remind tomorrow again.");
            return;
        }
        AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        if (am == null) { toast("Reminder service unavailable on this device."); return; }

        int notifId = (int) ((leadId & 0xFFFF) + 2000);
        Intent i = new Intent(this, ReminderReceiver.class);
        i.putExtra(ReminderReceiver.EXTRA_TITLE, "Follow up: " + name);
        i.putExtra(ReminderReceiver.EXTRA_TEXT, "Time to check in with " + name + " in " + businessName + ".");
        i.putExtra(ReminderReceiver.EXTRA_ID, notifId);

        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getBroadcast(this, notifId, i, flags);

        long triggerAt = System.currentTimeMillis() + (24L * 60L * 60L * 1000L);
        am.set(AlarmManager.RTC_WAKEUP, triggerAt, pi);
        toast("Reminder set for tomorrow: " + name);
    }

    private void showAddBusiness() {
        LinearLayout f = form();
        EditText name = field("Business / brand name");
        EditText niche = field("Industry or customer niche (optional)");
        f.addView(name); f.addView(niche);
        new AlertDialog.Builder(this).setTitle("Create a workspace").setView(f).setNegativeButton("Cancel", null).setPositiveButton("Create", (d, w) -> {
            String n = value(name);
            if (n.isEmpty()) { toast("Enter a business name"); return; }
            long id = db.addBusiness(n, value(niche));
            if (id > 0) {
                businessId = id; businessName = n; businessNiche = value(niche);
                getPreferences(0).edit().putLong("business_id", id).apply();
                tab = "Home"; render();
            } else toast("Could not create workspace");
        }).show();
    }

    private void chooseBusiness() {
        List<Long> ids = new ArrayList<>(); List<String> names = new ArrayList<>();
        Cursor c = db.listBusinesses();
        while (c.moveToNext()) { ids.add(c.getLong(0)); names.add(c.getString(c.getColumnIndexOrThrow("name"))); }
        c.close();
        names.add("+  Add another business");
        new AlertDialog.Builder(this).setTitle("Switch workspace").setItems(names.toArray(new String[0]), (d, which) -> {
            if (which == names.size() - 1) { showAddBusiness(); return; }
            Cursor item = db.listBusinesses();
            while (item.moveToNext()) {
                if (item.getLong(0) == ids.get(which)) { setActiveBusiness(item); break; }
            }
            item.close();
            getPreferences(0).edit().putLong("business_id", businessId).apply();
            tab = "Home"; render();
        }).show();
    }

    private void showAddChannel() {
        LinearLayout f = form();
        EditText platform = field("Platform (Instagram, Facebook, LinkedIn...)");
        EditText handle = field("Profile name / @handle");
        EditText note = field("Notes (optional)");
        f.addView(platform); f.addView(handle); f.addView(note);
        new AlertDialog.Builder(this).setTitle("Save a social profile").setView(f).setNegativeButton("Cancel", null).setPositiveButton("Save", (d, w) -> {
            if (value(platform).isEmpty() || value(handle).isEmpty()) { toast("Enter platform and profile name"); return; }
            db.addChannel(businessId, value(platform), value(handle), value(note)); render();
        }).show();
    }

    private void showAddPost() {
        LinearLayout f = form();
        EditText title = field("Post title / internal label");
        EditText platform = field("Target platform (optional)");
        EditText when = field("Planned date and time (e.g. 2026-11-25 18:00)");
        EditText copy = field("Caption / post content"); copy.setMinLines(4); copy.setGravity(Gravity.TOP);
        f.addView(title); f.addView(platform); f.addView(when); f.addView(copy);
        new AlertDialog.Builder(this).setTitle("Plan content").setView(f).setNegativeButton("Cancel", null).setPositiveButton("Save draft", (d, w) -> {
            if (value(title).isEmpty()) { toast("Add a post title"); return; }
            db.addPost(businessId, value(title), value(copy), value(platform), value(when), "Draft");
            tab = "Content"; render();
        }).show();
    }

    private void showAddLead() {
        LinearLayout f = form();
        EditText name = field("Person / company name");
        EditText contact = field("Phone, email or profile link");
        EditText source = field("Source (Reddit, Instagram, referral...)");
        EditText notes = field("Need, context or next follow-up"); notes.setMinLines(2);
        f.addView(name); f.addView(contact); f.addView(source); f.addView(notes);
        new AlertDialog.Builder(this).setTitle("Add a potential customer").setView(f).setNegativeButton("Cancel", null).setPositiveButton("Save lead", (d, w) -> {
            if (value(name).isEmpty()) { toast("Enter a name"); return; }
            db.addLead(businessId, value(name), value(contact), value(source), "New", value(notes));
            tab = "Leads"; render();
        }).show();
    }

    private void showAddInbox() {
        LinearLayout f = form();
        EditText platform = field("Platform");
        EditText person = field("Person / account name");
        EditText kind = field("Type (DM or Comment)");
        EditText message = field("Message / comment to follow up"); message.setMinLines(3); message.setGravity(Gravity.TOP);
        f.addView(platform); f.addView(person); f.addView(kind); f.addView(message);
        new AlertDialog.Builder(this).setTitle("Log a conversation").setView(f).setNegativeButton("Cancel", null).setPositiveButton("Save", (d, w) -> {
            if (value(message).isEmpty()) { toast("Add the message text"); return; }
            String k = value(kind).isEmpty() ? "DM" : value(kind);
            db.addInbox(businessId, value(platform), value(person), value(message), k);
            tab = "Inbox"; render();
        }).show();
    }

    private void showAddRule() {
        LinearLayout f = form();
        EditText keyword = field("Keyword / common question");
        EditText channel = field("Platform (optional)");
        EditText reply = field("Reply template"); reply.setMinLines(3); reply.setGravity(Gravity.TOP);
        f.addView(keyword); f.addView(channel); f.addView(reply);
        new AlertDialog.Builder(this).setTitle("Save a reply template").setView(f).setNegativeButton("Cancel", null).setPositiveButton("Save template", (d, w) -> {
            if (value(keyword).isEmpty() || value(reply).isEmpty()) { toast("Enter keyword and reply"); return; }
            db.addRule(businessId, value(keyword), value(reply), value(channel)); render();
        }).show();
    }

    private void showAddInsight() {
        LinearLayout f = form();
        EditText source = field("Where did you find it? (Reddit, review, call...)");
        EditText topic = field("Customer type / topic");
        EditText problem = field("What problem or request did they describe?"); problem.setMinLines(3); problem.setGravity(Gravity.TOP);
        EditText notes = field("Quote, link or extra context (optional)"); notes.setMinLines(2);
        f.addView(source); f.addView(topic); f.addView(problem); f.addView(notes);
        new AlertDialog.Builder(this).setTitle("Capture a customer insight").setView(f).setNegativeButton("Cancel", null).setPositiveButton("Save insight", (d, w) -> {
            if (value(topic).isEmpty() || value(problem).isEmpty()) { toast("Add a topic and describe the problem"); return; }
            db.addInsight(businessId, value(source), value(topic), value(problem), value(notes));
            tab = "Discover"; render();
        }).show();
    }

    private void showAddTask() {
        LinearLayout f = form();
        EditText title = field("Action to complete");
        EditText category = field("Category (research, content, outreach...)");
        EditText due = field("Target date (optional)");
        EditText detail = field("What does done look like?"); detail.setMinLines(2);
        f.addView(title); f.addView(category); f.addView(due); f.addView(detail);
        new AlertDialog.Builder(this).setTitle("Add a growth action").setView(f).setNegativeButton("Cancel", null).setPositiveButton("Add action", (d, w) -> {
            if (value(title).isEmpty()) { toast("Enter an action"); return; }
            db.addTask(businessId, value(title), value(detail), value(category).isEmpty() ? "GROWTH" : value(category), value(due)); render();
        }).show();
    }

    private void contactLead(String name, String contact) {
        String lower = contact.toLowerCase();
        if (lower.contains("@") && !lower.startsWith("http")) {
            Intent email = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + Uri.encode(contact)));
            email.putExtra(Intent.EXTRA_SUBJECT, "Following up — " + name);
            try { startActivity(email); } catch (Exception e) { copyText(contact); }
        } else {
            String digits = contact.replaceAll("[^0-9+]", "");
            if (digits.length() >= 7) {
                try { startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(digits)))); }
                catch (Exception e) { copyText(contact); }
            } else if (!contact.isEmpty()) openUrl(contact.startsWith("http") ? contact : "https://" + contact);
            else toast("No contact details saved for " + name);
        }
    }

    private void deleteActiveBusiness() {
        new AlertDialog.Builder(this).setTitle("Delete " + businessName + "?")
                .setMessage("This permanently deletes this workspace and all its local posts, leads, inbox notes, research and tasks from this phone.")
                .setNegativeButton("Cancel", null).setPositiveButton("Delete workspace", (d, w) -> {
                    db.deleteBusiness(businessId); businessId = -1; businessName = "No workspace"; businessNiche = "";
                    getPreferences(0).edit().remove("business_id").apply(); selectSavedBusiness(); tab = "Home"; render();
                }).show();
    }

    private void exportCsv() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("text/csv");
        intent.putExtra(Intent.EXTRA_TITLE, "ZeroToUsers-" + businessName.replaceAll("[^A-Za-z0-9_-]", "_") + ".csv");
        try { startActivityForResult(intent, EXPORT_REQUEST); }
        catch (Exception e) { toast("No file manager is available to save the export"); }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == EXPORT_REQUEST && resultCode == RESULT_OK && data != null && data.getData() != null) {
            try (OutputStream out = getContentResolver().openOutputStream(data.getData())) {
                if (out == null) throw new IllegalStateException("Could not open destination");
                out.write(buildCsv().getBytes(StandardCharsets.UTF_8));
                toast("Workspace CSV exported");
            } catch (Exception e) { toast("Export failed: " + e.getMessage()); }
        }
    }

    private String buildCsv() {
        StringBuilder out = new StringBuilder();
        out.append("ZeroToUsers workspace export\n");
        out.append("Business,").append(csv(businessName)).append("\n\n");
        String[] tables = {"channels", "posts", "leads", "inbox_notes", "reply_rules", "growth_tasks", "insights"};
        for (String table : tables) {
            Cursor c = db.list(table, businessId);
            out.append("TABLE,").append(csv(table)).append("\n");
            for (int i = 0; i < c.getColumnCount(); i++) {
                if (i > 0) out.append(',');
                out.append(csv(c.getColumnName(i)));
            }
            out.append('\n');
            while (c.moveToNext()) {
                for (int i = 0; i < c.getColumnCount(); i++) {
                    if (i > 0) out.append(',');
                    out.append(csv(c.isNull(i) ? "" : c.getString(i)));
                }
                out.append('\n');
            }
            out.append('\n'); c.close();
        }
        return out.toString();
    }

    private String csv(String value) {
        String v = value == null ? "" : value;
        return "\"" + v.replace("\"", "\"\"").replace("\r", " ").replace("\n", " ") + "\"";
    }

    private void shareText(String content) {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain"); send.putExtra(Intent.EXTRA_TEXT, content);
        try { startActivity(Intent.createChooser(send, "Share content with")); }
        catch (Exception e) { toast("No app is available to share this content"); }
    }

    private void copyText(String value) {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (clipboard != null) clipboard.setPrimaryClip(ClipData.newPlainText("ZeroToUsers", value));
        toast("Copied to clipboard");
    }

    private void openUrl(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
        catch (Exception e) { toast("Could not open this link"); }
    }

    private void confirmDelete(String message, Runnable action) {
        new AlertDialog.Builder(this).setMessage(message).setNegativeButton("Cancel", null).setPositiveButton("Delete", (d, w) -> action.run()).show();
    }

    private void stat(LinearLayout row, String label, int number) {
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(10), dp(12), dp(6), dp(11)); box.setBackground(round(CARD, 15));
        TextView n = text(String.valueOf(number), 22, INK, true);
        TextView l = text(label, 9, MUTED, true);
        box.addView(n); box.addView(l);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(73), 1);
        p.setMargins(dp(3), 0, dp(3), 0); row.addView(box, p);
    }

    private void card(LinearLayout parent) {
        activeCard = null;
        LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(15), dp(13), dp(15), dp(13)); c.setBackground(round(CARD, 17));
        LinearLayout.LayoutParams p = matchWrap(); p.bottomMargin = dp(10); parent.addView(c, p);
        if (parent == body) activeCard = c;
    }
    private LinearLayout destination(LinearLayout requested) { return requested == body && activeCard != null ? activeCard : requested; }
    private void title(LinearLayout p, String s) { TextView v = text(s, 16, INK, true); v.setPadding(0, dp(2), 0, dp(6)); destination(p).addView(v); }
    private void paragraph(LinearLayout p, String s) { TextView v = text(s, 13, MUTED, false); v.setLineSpacing(dp(3), 1f); v.setPadding(0, 0, 0, dp(7)); destination(p).addView(v); }
    private void label(LinearLayout p, String s) { TextView v = text(s.toUpperCase(), 10, PURPLE, true); v.setPadding(0, 0, 0, dp(6)); destination(p).addView(v); }
    private void smallNote(LinearLayout p, String s) { TextView v = text(s, 11, MUTED, false); v.setPadding(0, dp(2), 0, dp(8)); destination(p).addView(v); }
    private void sectionTitle(LinearLayout p, String s) {
        if (p == body) activeCard = null;
        TextView v = text(s, 17, INK, true); v.setPadding(0, dp(15), 0, dp(8)); p.addView(v);
    }
    private void emptyHint(String head, String detail) { card(body); title(body, head); paragraph(body, detail); }
    private void addButton(LinearLayout p, String value, boolean primary, Runnable action) {
        if (p == body) activeCard = null;
        Button b = button(value, primary); LinearLayout.LayoutParams lp = matchWrap(); lp.bottomMargin = dp(8); p.addView(b, lp);
        b.setOnClickListener(v -> action.run());
    }
    private Button button(String s, boolean primary) {
        Button b = new Button(this); b.setText(s); b.setTextSize(13); b.setAllCaps(false);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD); b.setTextColor(primary ? Color.WHITE : INK);
        b.setMinHeight(dp(43)); b.setMinimumHeight(dp(43)); b.setPadding(dp(12), dp(4), dp(12), dp(4));
        b.setBackground(round(primary ? PURPLE : Color.WHITE, 13)); return b;
    }
    private TextView text(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD); return t;
    }
    private EditText field(String hint) {
        EditText e = new EditText(this); e.setSingleLine(false); e.setTextSize(14); e.setHint(hint);
        e.setTextColor(INK); e.setHintTextColor(MUTED); e.setPadding(dp(12), dp(9), dp(12), dp(9));
        e.setBackground(round(Color.rgb(239, 241, 247), 12));
        LinearLayout.LayoutParams lp = matchWrap(); lp.bottomMargin = dp(9); e.setLayoutParams(lp); return e;
    }
    private LinearLayout form() {
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(18), dp(8), dp(18), dp(2)); return l;
    }
    private GradientDrawable round(int color, int radius) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius));
        d.setStroke(dp(1), LINE); return d;
    }
    private LinearLayout.LayoutParams matchWrap() { return new LinearLayout.LayoutParams(-1, -2); }
    private int dp(int n) { return (int) (n * getResources().getDisplayMetrics().density + 0.5f); }
    private String value(EditText e) { return e.getText().toString().trim(); }
    private String safe(String s) { return s == null ? "" : s; }
    private String nextStage(String s) {
        switch (s) { case "New": return "Contacted"; case "Contacted": return "Interested"; case "Interested": return "Customer"; default: return "New"; }
    }
    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
}
