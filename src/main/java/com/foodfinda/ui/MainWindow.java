package com.foodfinda.ui;

import com.formdev.flatlaf.FlatLightLaf;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.text.NumberFormat;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;

/** FoodFinda desktop ordering UI. All UI is constructed on the Swing EDT. */
public final class MainWindow {
    private final JFrame frame = new JFrame("FoodFinda");
    private final JPanel pages = new JPanel(new CardLayout());
    private final JPanel sidebar = new JPanel(new BorderLayout(0, 18));
    private final JPanel nav = new JPanel();
    private final List<FoodPlace> restaurants = Demo.menu();
    private final List<CartLine> cart = new ArrayList<>();
    private final List<PastOrder> orders = new ArrayList<>();
    private final Map<String, JButton> navButtons = new LinkedHashMap<>();
    private String currentPage = "Home", filterCategory = "All", query = "";
    private FoodPlace selected = restaurants.get(0);
    private JLabel cartCount;
    private JPanel menuRows;
    private boolean collapsed;
    private boolean dark;
    private String payment = "Cash on delivery";
    private String mapAddress = "Quezon City, Metro Manila";
    private String mapStyle = "Standard";
    private MapCanvas mapCanvas;
    private static final Color YELLOW = new Color(253,203,65), LIGHT_YELLOW = new Color(255,244,184),
            CANVAS = new Color(212,212,212), MAIN = new Color(243,243,243), INK = new Color(25,25,25),
            MUTED = new Color(107,107,107), RED = new Color(255,0,0);

    public MainWindow(Object ignoredExistingApp) {
        FlatLightLaf.setup();
        UIManager.put("defaultFont", new Font("Poppins", Font.PLAIN, 13));
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setMinimumSize(new Dimension(1280,720));
        frame.setSize(1440,900); frame.setLocationRelativeTo(null);
        JPanel background = new JPanel(new GridBagLayout()); background.setBackground(CANVAS);
        JPanel shell = new JPanel(new BorderLayout(12,0)); shell.setBackground(CANVAS);
        shell.setBorder(new EmptyBorder(14,14,14,14));
        sidebar.setBackground(Color.WHITE); sidebar.setPreferredSize(new Dimension(230,0)); sidebar.setBorder(new EmptyBorder(25,18,18,18));
        shell.add(sidebar, BorderLayout.WEST);
        pages.setBackground(MAIN);
        pages.add(buildHome(), "Home"); pages.add(buildDashboard(), "Map"); pages.add(buildRestaurants(), "Restaurants");
        pages.add(buildMenu(), "Menu"); pages.add(buildCheckout(), "Checkout");
        pages.add(buildOrders(), "Orders"); pages.add(buildSettings(), "Settings");
        shell.add(pages, BorderLayout.CENTER); background.add(shell); frame.setContentPane(background);
        rebuildSidebar(); showPage("Home");
    }

    public void setRestaurantSelectionHandler(Consumer<com.foodfinda.models.Restaurant> handler) { }
    public void show() { frame.setVisible(true); }

    private void rebuildSidebar() {
        sidebar.removeAll();
        sidebar.setPreferredSize(new Dimension(collapsed?76:230,0));
        JPanel brand = new JPanel(new BorderLayout()); brand.setOpaque(false);
        JLabel title = label(collapsed ? "DF" : "Dashboard", 20, true, INK);
        JButton chevron = textButton(collapsed ? ">" : "<", 18, INK); chevron.addActionListener(e -> { collapsed=!collapsed; rebuildSidebar(); });
        brand.add(title, BorderLayout.CENTER); brand.add(chevron, BorderLayout.EAST); sidebar.add(brand, BorderLayout.NORTH);
        nav.setOpaque(false); nav.setLayout(new BoxLayout(nav,BoxLayout.Y_AXIS)); nav.removeAll(); navButtons.clear();
        for (String name : List.of("Home","Map","Orders","Restaurant")) addNav(name, name.equals("Restaurant") ? "Restaurants" : name);
        sidebar.add(nav, BorderLayout.CENTER);
        JPanel bottom = new JPanel(new BorderLayout()); bottom.setOpaque(false); addNav(bottom,"Settings","Settings"); sidebar.add(bottom,BorderLayout.SOUTH);
        sidebar.revalidate(); sidebar.repaint();
    }
    private void addNav(String text, String target) { JButton b=navButton(text,target); nav.add(b); }
    private void addNav(JPanel host,String text,String target) { JButton b=navButton(text,target); host.add(b); }
    private JButton navButton(String text,String target) {
        JButton b=new JButton(collapsed?"":text, new NavIcon(text));
        b.setHorizontalAlignment(SwingConstants.LEFT); b.setIconTextGap(12); b.setFont(font(14,true));
        boolean active=currentPage.equals(target)|| (target.equals("Restaurants")&&currentPage.equals("Menu"));
        b.setBackground(active?YELLOW:Color.WHITE); b.setForeground(INK); b.setFocusPainted(false); b.setBorder(new EmptyBorder(13,14,13,8)); b.setMaximumSize(new Dimension(Integer.MAX_VALUE,48));
        b.addActionListener(e->showPage(target)); navButtons.put(target,b); return b;
    }

    /** Small vector icons stay crisp across fonts and avoid broken Unicode glyphs. */
    private static final class NavIcon implements Icon {
        private final String name;
        NavIcon(String name) { this.name=name; }
        public int getIconWidth() { return 20; }
        public int getIconHeight() { return 20; }
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g=(Graphics2D)graphics.create();
            g.translate(x,y); g.setColor(component.getForeground());
            g.setStroke(new BasicStroke(1.8f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
            switch(name) {
                case "Home" -> {
                    g.drawLine(2,9,10,2); g.drawLine(10,2,18,9);
                    g.drawRoundRect(4,8,12,10,2,2); g.drawLine(9,18,9,12); g.drawLine(12,18,12,12);
                }
                case "Map" -> {
                    g.drawLine(2,5,7,3); g.drawLine(7,3,13,5); g.drawLine(13,5,18,3);
                    g.drawLine(2,5,2,17); g.drawLine(2,17,7,15); g.drawLine(7,15,13,17);
                    g.drawLine(13,17,18,15); g.drawLine(18,3,18,15);
                    g.drawLine(7,3,7,15); g.drawLine(13,5,13,17);
                }
                case "Restaurant" -> {
                    g.drawLine(4,2,4,7); g.drawLine(7,2,7,7); g.drawLine(10,2,10,7);
                    g.drawArc(3,5,8,6,180,180); g.drawLine(7,11,7,18);
                    g.drawLine(16,2,14,8); g.drawLine(14,8,17,8); g.drawLine(17,8,17,18);
                }
                case "Settings" -> {
                    g.drawOval(6,6,8,8); g.drawOval(8,8,4,4);
                    g.drawLine(10,1,10,5); g.drawLine(10,15,10,19);
                    g.drawLine(1,10,5,10); g.drawLine(15,10,19,10);
                    g.drawLine(4,4,6,6); g.drawLine(14,14,16,16);
                    g.drawLine(16,4,14,6); g.drawLine(6,14,4,16);
                }
                default -> g.drawRoundRect(3,3,14,14,3,3);
            }
            g.dispose();
        }
    }
    private void showPage(String page) { currentPage=page; ((CardLayout)pages.getLayout()).show(pages,page); rebuildSidebar(); if(page.equals("Orders"))refreshOrders(); }

    private JPanel page(String title, boolean search) {
        JPanel root=new JPanel(new BorderLayout(0,18)); root.setBackground(MAIN); root.setBorder(new EmptyBorder(30,36,28,36));
        JPanel header=new JPanel(new BorderLayout()); header.setOpaque(false); header.add(label(title,28,true,INK),BorderLayout.WEST);
        if(search){ SearchField f=new SearchField("Search"); f.setPreferredSize(new Dimension(280,42)); header.add(f,BorderLayout.EAST); }
        root.add(header,BorderLayout.NORTH); return root;
    }
    private JPanel buildHome() {
        JPanel p=page("Home",true); JPanel body=new JPanel(); body.setOpaque(false); body.setLayout(new BoxLayout(body,BoxLayout.Y_AXIS));
        body.add(label("Categories",20,true,INK)); body.add(Box.createVerticalStrut(14));
        JPanel cats=new JPanel(new GridLayout(1,3,16,0)); cats.setOpaque(false);
        for(String c:List.of("japanese food","filipino food","fast food")){ RoundedPanel card=new RoundedPanel(Color.WHITE,8,INK,2); card.setLayout(new BorderLayout(12,0)); card.setBorder(new EmptyBorder(10,12,10,12)); card.add(new ImagePlaceholder(90,76,8,false,null),BorderLayout.WEST); JLabel l=label(c,17,true,INK); l.setHorizontalAlignment(SwingConstants.CENTER); card.add(l,BorderLayout.CENTER); card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); card.addMouseListener(click(e->showPage("Restaurants"))); cats.add(card); }
        cats.setPreferredSize(new Dimension(800,100)); body.add(cats); body.add(Box.createVerticalStrut(28)); body.add(label("Featured",21,true,INK)); body.add(Box.createVerticalStrut(12));
        JPanel featured=new JPanel(new GridLayout(1,2,18,0)); featured.setOpaque(false); featured.add(restaurantCard(restaurants.get(0))); featured.add(restaurantCard(restaurants.get(1))); body.add(featured);
        p.add(scroll(body),BorderLayout.CENTER); return p;
    }
    private JPanel buildDashboard() {
        JPanel p=page("Map",false);
        JPanel content=new JPanel(new BorderLayout(0,16)); content.setOpaque(false);
        RoundedPanel mapCard=new RoundedPanel(Color.WHITE,14,null,0);
        mapCard.setLayout(new BorderLayout(0,12)); mapCard.setBorder(new EmptyBorder(18,20,18,20));
        JPanel header=new JPanel(new BorderLayout(12,0)); header.setOpaque(false);
        JPanel heading=new JPanel(); heading.setOpaque(false); heading.setLayout(new BoxLayout(heading,BoxLayout.Y_AXIS));
        heading.add(label("Delivery map",20,true,INK)); heading.add(label("Set the address and map display options",13,false,MUTED));
        header.add(heading,BorderLayout.WEST);
        JPanel controls=new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0)); controls.setOpaque(false);
        JTextField address=new JTextField(mapAddress,22); address.putClientProperty("JTextField.placeholderText","Enter an address or area"); address.setPreferredSize(new Dimension(260,38));
        JComboBox<String> style=new JComboBox<>(new String[]{"Standard","Light","Satellite"}); style.setSelectedItem(mapStyle);
        JButton update=roundButton("Update map",YELLOW,13,38,0);
        update.addActionListener(e->{String value=address.getText().trim();if(value.isEmpty()){JOptionPane.showMessageDialog(frame,"Enter an address or area first.","Map location",JOptionPane.INFORMATION_MESSAGE);return;}mapAddress=value;mapStyle=(String)style.getSelectedItem();mapCanvas.setLocationText(mapAddress);mapCanvas.setMapStyle(mapStyle);});
        controls.add(address); controls.add(style); controls.add(update); header.add(controls,BorderLayout.EAST);
        mapCard.add(header,BorderLayout.NORTH);
        mapCanvas=new MapCanvas(mapAddress,mapStyle); mapCanvas.setPreferredSize(new Dimension(900,490)); mapCard.add(mapCanvas,BorderLayout.CENTER);
        content.add(mapCard,BorderLayout.CENTER);
        RoundedPanel footer=new RoundedPanel(Color.WHITE,12,null,0); footer.setLayout(new BorderLayout(10,0)); footer.setBorder(new EmptyBorder(14,18,14,18));
        footer.add(label("Current map area",14,true,INK),BorderLayout.WEST);
        JLabel location=label(mapAddress,14,false,MUTED); footer.add(location,BorderLayout.CENTER);
        JButton restaurantArea=pill("Use restaurant area",false);
        restaurantArea.addActionListener(e->{mapAddress=selected.branch;address.setText(mapAddress);location.setText(mapAddress);mapCanvas.setLocationText(mapAddress);});
        footer.add(restaurantArea,BorderLayout.EAST); content.add(footer,BorderLayout.SOUTH);
        p.add(content,BorderLayout.CENTER); return p;
    }
    private JPanel buildRestaurants() {
        JPanel p=page("Restaurants",true); JPanel grid=new JPanel(new GridLayout(0,2,18,18)); grid.setOpaque(false);
        restaurants.forEach(r->grid.add(restaurantCard(r))); p.add(scroll(grid),BorderLayout.CENTER); return p;
    }
    private JPanel restaurantCard(FoodPlace place) {
        RoundedPanel card=new RoundedPanel(Color.WHITE,12,null,0); card.setLayout(new BorderLayout()); card.setBorder(new EmptyBorder(12,12,12,12));
        JPanel cover=new JPanel(null); cover.setOpaque(false); ImagePlaceholder image=new ImagePlaceholder(360,150,10,false,place.cover); image.setBounds(0,0,360,150); cover.add(image);
        ImagePlaceholder logo=new ImagePlaceholder(68,68,34,true,null); logo.setBounds(275,115,68,68); cover.add(logo); cover.setPreferredSize(new Dimension(360,188)); card.add(cover,BorderLayout.NORTH);
        JPanel details=new JPanel(); details.setOpaque(false); details.setLayout(new BoxLayout(details,BoxLayout.Y_AXIS)); details.add(label(place.name.toUpperCase(Locale.ROOT),17,true,INK)); details.add(label(place.cuisine,13,false,MUTED));
        details.add(Box.createVerticalStrut(12)); details.add(label("â˜…  4.8     â—·  20-30 mins     âŒ–  " + place.branch,12,true,new Color(180,130,0))); card.add(details,BorderLayout.CENTER);
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); card.addMouseListener(click(e->{selected=place;showPage("Menu");refreshMenu();})); return card;
    }
    private JPanel buildMenu() {
        JPanel p=page("Restaurant",false); JPanel body=new JPanel(); body.setOpaque(false); body.setLayout(new BoxLayout(body,BoxLayout.Y_AXIS));
        JButton back=textButton("< Back",14,false); back.addActionListener(e->showPage("Restaurants")); body.add(back); body.add(Box.createVerticalStrut(8));
        RoundedPanel hero=new RoundedPanel(Color.WHITE,12,null,0); hero.setLayout(new BorderLayout(14,8)); hero.setBorder(new EmptyBorder(18,18,18,18)); hero.add(new ImagePlaceholder(84,84,42,true,null),BorderLayout.WEST);
        JPanel head=new JPanel(); head.setOpaque(false); head.setLayout(new BoxLayout(head,BoxLayout.Y_AXIS)); head.add(label(selected.name,22,true,INK)); head.add(label("Good food, made for sharing",13,false,MUTED));
        JPanel pills=new JPanel(new FlowLayout(FlowLayout.LEFT,7,9)); pills.setOpaque(false);
        for(String category:List.of("All","Family Plan","Chicken Joy","Yum Burger","Jolly Spaghetti")){JButton b=pill(category,category.equals(filterCategory));b.addActionListener(e->{filterCategory=category;refreshMenu();});pills.add(b);} head.add(pills); hero.add(head,BorderLayout.CENTER); body.add(hero); body.add(Box.createVerticalStrut(14));
        RoundedPanel products=new RoundedPanel(Color.WHITE,12,null,0); products.setLayout(new BorderLayout(0,10)); products.setBorder(new EmptyBorder(16,16,16,16));
        JPanel tools=new JPanel(new BorderLayout());tools.setOpaque(false);JButton cartBtn=textButton("ðŸ›’  Cart",17,true);cartBtn.addActionListener(e->showCart());tools.add(cartBtn,BorderLayout.WEST);SearchField search=new SearchField("Search menu");search.setPreferredSize(new Dimension(250,40));search.addDocumentListener(doc(()->{query=search.getText();refreshMenu();}));tools.add(search,BorderLayout.EAST);
        menuRows=new JPanel();menuRows.setOpaque(false);menuRows.setLayout(new BoxLayout(menuRows,BoxLayout.Y_AXIS));products.add(tools,BorderLayout.NORTH);products.add(menuRows,BorderLayout.CENTER);body.add(products);p.add(scroll(body),BorderLayout.CENTER);return p;
    }
    private void refreshMenu(){if(menuRows==null)return;menuRows.removeAll();for(FoodItem item:selected.items){if(!filterCategory.equals("All")&&!item.category.equalsIgnoreCase(filterCategory))continue;if(!query.isBlank()&&!item.name.toLowerCase().contains(query.toLowerCase()))continue;menuRows.add(menuRow(item));menuRows.add(Box.createVerticalStrut(9));}menuRows.revalidate();menuRows.repaint();}
    private JPanel menuRow(FoodItem item){RoundedPanel row=new RoundedPanel(new Color(246,246,246),10,null,0);row.setLayout(new BorderLayout(13,0));row.setBorder(new EmptyBorder(10,12,10,12));row.add(new ImagePlaceholder(86,76,8,false,item.image),BorderLayout.WEST);JPanel info=new JPanel();info.setOpaque(false);info.setLayout(new BoxLayout(info,BoxLayout.Y_AXIS));info.add(label(item.name,16,true,INK));info.add(label(item.description,12,false,MUTED));info.add(Box.createVerticalStrut(8));info.add(label(money(item.price),15,true,INK));row.add(info,BorderLayout.CENTER);JButton plus=roundButton("+",YELLOW,20,42,42);plus.addActionListener(e->showItemDialog(item));row.add(plus,BorderLayout.EAST);row.setMaximumSize(new Dimension(Integer.MAX_VALUE,100));return row;}
    private JPanel buildCheckout(){
        JPanel p=page("Checkout",false);JPanel columns=new JPanel(new GridLayout(1,2,18,0));columns.setOpaque(false);JPanel left=new JPanel();left.setOpaque(false);left.setLayout(new BoxLayout(left,BoxLayout.Y_AXIS));
        left.add(infoCard("âŒ–  Delivery Address","123 Sampaguita Street","Quezon City, Metro Manila",true));left.add(Box.createVerticalStrut(12));left.add(infoCard("â™™  Personal Details","Alex Morgan","alex@example.com  Â·  0917 555 0101",false));left.add(Box.createVerticalStrut(12));
        RoundedPanel paymentCard=new RoundedPanel(Color.WHITE,8,INK,1);paymentCard.setLayout(new BoxLayout(paymentCard,BoxLayout.Y_AXIS));paymentCard.setBorder(new EmptyBorder(16,17,16,17));paymentCard.add(label("Payment",17,true,INK));ButtonGroup group=new ButtonGroup();for(String method:List.of("Cash on delivery","GCash","Paymaya")){JRadioButton rb=new JRadioButton("   "+method);rb.setOpaque(false);rb.setFont(font(14,false));rb.setSelected(method.equals(payment));rb.addActionListener(e->payment=method);group.add(rb);paymentCard.add(rb);}left.add(paymentCard);
        RoundedPanel summary=new RoundedPanel(Color.WHITE,10,null,0);summary.setLayout(new BoxLayout(summary,BoxLayout.Y_AXIS));summary.setBorder(new EmptyBorder(18,18,18,18));summary.add(label("Order from",17,true,INK));summary.add(label(selected.name,14,false,MUTED));summary.add(Box.createVerticalStrut(12));for(CartLine line:cart){summary.add(label(line.quantity+"x  "+line.item.name+"    "+money(line.total()),14,false,INK));summary.add(Box.createVerticalStrut(7));}if(cart.isEmpty())summary.add(label("Your cart is empty",13,false,MUTED));summary.add(Box.createVerticalStrut(16));summary.add(label("Subtotal                         "+money(subtotal()),14,false,INK));summary.add(label("Delivery Fee                    "+money(50),14,false,INK));summary.add(label("Total                                 "+money(subtotal()+50),18,true,INK));summary.add(Box.createVerticalStrut(15));JButton place=roundButton("Place Order",YELLOW,14,50,0);place.setAlignmentX(Component.CENTER_ALIGNMENT);place.addActionListener(e->placeOrder());summary.add(place);JButton cancel=roundButton("Cancel",new Color(225,225,225),14,44,0);cancel.setAlignmentX(Component.CENTER_ALIGNMENT);cancel.addActionListener(e->showPage("Menu"));summary.add(Box.createVerticalStrut(8));summary.add(cancel);columns.add(left);columns.add(summary);p.add(scroll(columns),BorderLayout.CENTER);return p;
    }
    private JPanel infoCard(String title,String line1,String line2,boolean note){RoundedPanel c=new RoundedPanel(Color.WHITE,8,INK,1);c.setLayout(new BorderLayout(8,8));c.setBorder(new EmptyBorder(15,16,15,16));JPanel top=new JPanel(new BorderLayout());top.setOpaque(false);top.add(label(title,17,true,INK),BorderLayout.WEST);JButton change=pill("Change",false);top.add(change,BorderLayout.EAST);c.add(top,BorderLayout.NORTH);JPanel text=new JPanel();text.setOpaque(false);text.setLayout(new BoxLayout(text,BoxLayout.Y_AXIS));text.add(label(line1,15,true,INK));text.add(label(line2,13,false,MUTED));if(note){JTextArea area=new JTextArea("Note",2,20);area.setForeground(MUTED);text.add(Box.createVerticalStrut(8));text.add(area);}c.add(text,BorderLayout.CENTER);c.setMaximumSize(new Dimension(Integer.MAX_VALUE,note?180:105));return c;}
    private JPanel buildOrders(){JPanel p=page("Orders",false);JPanel list=new JPanel();list.setOpaque(false);list.setLayout(new BoxLayout(list,BoxLayout.Y_AXIS));p.add(scroll(list),BorderLayout.CENTER);ordersPanel=list;refreshOrders();return p;}
    private JPanel ordersPanel;
    private void refreshOrders(){if(ordersPanel==null)return;ordersPanel.removeAll();if(orders.isEmpty()){JLabel empty=label("No orders yet",24,true,INK);empty.setAlignmentX(Component.CENTER_ALIGNMENT);ordersPanel.add(Box.createVerticalStrut(130));ordersPanel.add(empty);JButton browse=roundButton("Browse restaurants",YELLOW,14,48,220);browse.setAlignmentX(Component.CENTER_ALIGNMENT);browse.addActionListener(e->showPage("Restaurants"));ordersPanel.add(Box.createVerticalStrut(18));ordersPanel.add(browse);}else for(PastOrder o:orders){RoundedPanel c=new RoundedPanel(Color.WHITE,10,null,0);c.setLayout(new BoxLayout(c,BoxLayout.Y_AXIS));c.setBorder(new EmptyBorder(17,18,17,18));c.add(label(o.restaurant,18,true,INK));c.add(label(o.items,13,false,MUTED));c.add(label(money(o.total)+"  Â·  "+o.status(),15,true,INK));ordersPanel.add(c);ordersPanel.add(Box.createVerticalStrut(12));}ordersPanel.revalidate();ordersPanel.repaint();}
    private JPanel buildSettings(){JPanel p=new JPanel(new BorderLayout());p.setBackground(YELLOW);p.setBorder(new EmptyBorder(28,28,28,28));JPanel inner=new JPanel();inner.setBackground(Color.WHITE);inner.setBorder(new EmptyBorder(22,24,22,24));inner.setLayout(new BoxLayout(inner,BoxLayout.Y_AXIS));inner.add(label("Settings",26,true,INK));inner.add(Box.createVerticalStrut(12));inner.add(settingsCard("Your Account","Alex Morgan   Â·   alex@example.com","Change Photo     Change Password"));inner.add(settingsCard("Order Settings","Manage your payment methods","Delivery Preferences"));inner.add(settingsCard("Notification","Notifications", "Toggle"));JPanel appearance=settingsCard("Appearance","Light Mode","Dark Mode");JToggleButton mode=new JToggleButton("Dark Mode");mode.setSelected(dark);mode.addActionListener(e->{dark=mode.isSelected();updateTheme();});appearance.add(mode);inner.add(appearance);p.add(scroll(inner),BorderLayout.CENTER);return p;}
    private JPanel settingsCard(String title,String a,String b){RoundedPanel c=new RoundedPanel(LIGHT_YELLOW,12,null,0);c.setLayout(new BoxLayout(c,BoxLayout.Y_AXIS));c.setBorder(new EmptyBorder(16,18,16,18));c.add(label(title,18,true,INK));c.add(Box.createVerticalStrut(8));c.add(label(a,14,false,INK));c.add(label(b,14,false,INK));c.setMaximumSize(new Dimension(Integer.MAX_VALUE,125));return c;}

    private void showItemDialog(FoodItem item){JDialog d=new JDialog(frame,true);d.setUndecorated(true);RoundedPanel content=new RoundedPanel(Color.WHITE,18,null,0);content.setLayout(new BorderLayout(0,12));content.setBorder(new EmptyBorder(12,12,18,12));JPanel hero=new JPanel(new BorderLayout());hero.setBackground(YELLOW);hero.add(new ImagePlaceholder(360,205,14,false,item.image),BorderLayout.CENTER);JButton close=textButton("Ã—",25,true);close.addActionListener(e->d.dispose());hero.add(close,BorderLayout.EAST);content.add(hero,BorderLayout.NORTH);JPanel mid=new JPanel();mid.setOpaque(false);mid.setLayout(new BoxLayout(mid,BoxLayout.Y_AXIS));mid.add(label(item.name,23,true,INK));mid.add(label(money(item.price),16,true,INK));JSpinner qty=new JSpinner(new SpinnerNumberModel(1,1,99,1));qty.setMaximumSize(new Dimension(100,38));mid.add(Box.createVerticalStrut(10));mid.add(qty);content.add(mid,BorderLayout.CENTER);JButton add=roundButton("Add to Cart",YELLOW,15,48,0);add.addActionListener(e->{CartLine existing=cart.stream().filter(x->x.item==item).findFirst().orElse(null);if(existing==null)cart.add(new CartLine(item,(Integer)qty.getValue()));else existing.quantity+=(Integer)qty.getValue();d.dispose();});content.add(add,BorderLayout.SOUTH);d.setContentPane(content);d.setSize(400,440);d.setLocationRelativeTo(frame);d.setVisible(true);}
    private void showCart(){JDialog d=new JDialog(frame,true);d.setTitle("All orders");JPanel body=new JPanel();body.setBorder(new EmptyBorder(18,20,18,20));body.setLayout(new BoxLayout(body,BoxLayout.Y_AXIS));JPanel title=new JPanel(new BorderLayout());title.add(label("All orders",22,true,INK));JButton close=textButton("Ã—",22,true);close.addActionListener(e->d.dispose());title.add(close,BorderLayout.EAST);body.add(title);if(cart.isEmpty())body.add(label("Your cart is empty.",14,false,MUTED));for(CartLine line:new ArrayList<>(cart)){JPanel row=new JPanel(new BorderLayout(12,0));row.setBorder(new EmptyBorder(10,0,10,0));row.add(new ImagePlaceholder(60,54,8,false,line.item.image),BorderLayout.WEST);row.add(label(line.quantity+"x  "+line.item.name+"    "+money(line.total()),14,true,INK));JButton remove=textButton("Remove",12,false);remove.setForeground(RED);remove.addActionListener(e->{cart.remove(line);d.dispose();showCart();});row.add(remove,BorderLayout.EAST);body.add(row);}body.add(Box.createVerticalStrut(12));body.add(label("Subtotal                       "+money(subtotal()),16,true,INK));JButton checkout=roundButton("Go to checkout",YELLOW,14,46,0);checkout.addActionListener(e->{d.dispose();showPage("Checkout");});body.add(checkout);d.setContentPane(body);d.setSize(430,540);d.setLocationRelativeTo(frame);d.setVisible(true);}
    private void placeOrder(){if(cart.isEmpty()){JOptionPane.showMessageDialog(frame,"Add an item before placing your order.");return;}String names=cart.stream().map(x->x.quantity+"x "+x.item.name).reduce((a,b)->a+", "+b).orElse("");orders.add(new PastOrder(selected.name,names,subtotal()+50));cart.clear();refreshOrders();showPage("Orders");}
    private void updateTheme(){Color bg=dark?new Color(45,45,45):MAIN;pages.setBackground(bg);for(Component c:pages.getComponents())if(c instanceof JPanel j)j.setBackground(bg);frame.repaint();}

    private static JPanel scroll(JComponent c){JScrollPane s=new JScrollPane(c);s.setBorder(null);s.getViewport().setBackground(MAIN);s.getVerticalScrollBar().setUnitIncrement(18);s.getVerticalScrollBar().setPreferredSize(new Dimension(8,0));JPanel wrap=new JPanel(new BorderLayout());wrap.setOpaque(false);wrap.add(s);return wrap;}
    private static JLabel label(String text,int size,boolean bold,Color color){JLabel l=new JLabel(text);l.setFont(font(size,bold));l.setForeground(color);return l;}
    private static Font font(int size,boolean bold){return new Font("Poppins",bold?Font.BOLD:Font.PLAIN,size);}
    private static JButton textButton(String text,int size,Color color){JButton b=new JButton(text);b.setFont(font(size,true));b.setForeground(color);b.setContentAreaFilled(false);b.setBorderPainted(false);b.setFocusPainted(false);return b;}
    private static JButton textButton(String text,int size,boolean bold){return textButton(text,size,INK);}
    private static JButton roundButton(String text,Color bg,int fs,int h,int width){JButton b=new JButton(text);b.setFont(font(fs,true));b.setBackground(bg);b.setForeground(INK);b.setFocusPainted(false);b.setBorder(new EmptyBorder(9,18,9,18));if(width>0)b.setPreferredSize(new Dimension(width,h));else b.setPreferredSize(new Dimension(220,h));b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));return b;}
    private static JButton pill(String text,boolean active){JButton b=roundButton(text,active?YELLOW:new Color(237,237,237),12,34,0);b.setPreferredSize(new Dimension(text.length()*8+28,34));return b;}
    private static String money(double amount){NumberFormat f=NumberFormat.getNumberInstance(Locale.US);f.setMinimumFractionDigits(2);f.setMaximumFractionDigits(2);return "â‚±"+f.format(amount);}
    private double subtotal(){return cart.stream().mapToDouble(CartLine::total).sum();}
    private static MouseAdapter click(java.util.function.Consumer<MouseEvent> action){return new MouseAdapter(){public void mouseClicked(MouseEvent e){action.accept(e);}};}
    private static DocumentListener doc(Runnable r){return new DocumentListener(){public void insertUpdate(DocumentEvent e){r.run();}public void removeUpdate(DocumentEvent e){r.run();}public void changedUpdate(DocumentEvent e){r.run();}};}

    private static final class SearchField extends JPanel{private final JTextField field=new JTextField();SearchField(String placeholder){setLayout(new BorderLayout(6,0));setBackground(Color.WHITE);setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(220,220,220)),new EmptyBorder(5,12,5,10)));field.setBorder(null);field.setOpaque(false);field.putClientProperty("JTextField.placeholderText",placeholder);add(field,BorderLayout.CENTER);add(label("âŒ•",20,true,MUTED),BorderLayout.EAST);}String getText(){return field.getText();}void addDocumentListener(DocumentListener listener){field.getDocument().addDocumentListener(listener);}}
    private static final class MapCanvas extends JPanel {
        private String location;
        private String style;
        MapCanvas(String location,String style){this.location=location;this.style=style;setOpaque(true);}
        void setLocationText(String value){location=value;repaint();}
        void setMapStyle(String value){style=value;repaint();}
        @Override protected void paintComponent(Graphics graphics){
            super.paintComponent(graphics);Graphics2D g=(Graphics2D)graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            Color background=switch(style){case "Satellite"->new Color(48,76,67);case "Light"->new Color(250,250,247);default->new Color(233,239,230);};
            Color roads=switch(style){case "Satellite"->new Color(173,185,155);case "Light"->new Color(224,224,218);default->Color.WHITE;};
            Color blocks=switch(style){case "Satellite"->new Color(60,94,77);case "Light"->new Color(241,240,231);default->new Color(218,231,211);};
            g.setColor(background);g.fillRect(0,0,getWidth(),getHeight());
            // Parks and blocks give the dashboard a readable map preview without a network dependency.
            g.setColor(blocks);g.fillRoundRect(30,34,Math.max(100,getWidth()/5),Math.max(70,getHeight()/4),22,22);
            g.fillRoundRect(getWidth()/2+45,26,Math.max(120,getWidth()/4),Math.max(70,getHeight()/5),22,22);
            g.fillRoundRect(45,getHeight()/2+35,Math.max(140,getWidth()/4),Math.max(75,getHeight()/4),22,22);
            g.fillRoundRect(getWidth()/2+90,getHeight()/2+25,Math.max(100,getWidth()/4),Math.max(70,getHeight()/4),22,22);
            g.setStroke(new BasicStroke(13,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.setColor(roads);
            g.drawLine(-20,getHeight()/3,getWidth()+20,getHeight()/3+38);g.drawLine(-20,getHeight()*2/3,getWidth()+20,getHeight()*2/3-28);
            g.drawLine(getWidth()/3,-20,getWidth()/3+44,getHeight()+20);g.drawLine(getWidth()*2/3,-20,getWidth()*2/3-30,getHeight()+20);
            g.setStroke(new BasicStroke(3));g.setColor(new Color(213,183,99));g.drawLine(-20,getHeight()/2,getWidth()+20,getHeight()/2+18);
            int x=getWidth()/2,y=getHeight()/2;g.setColor(new Color(232,78,63));g.fillOval(x-16,y-16,32,32);g.setColor(Color.WHITE);g.fillOval(x-6,y-6,12,12);
            g.setColor(style.equals("Satellite")?Color.WHITE:INK);g.setFont(font(14,true));g.drawString(location,x+23,y-10);
            g.setColor(style.equals("Satellite")?new Color(240,240,240):MUTED);g.setFont(font(12,false));g.drawString("Map preview  Â·  "+style,18,getHeight()-18);
            g.dispose();
        }
    }
    private static final class RoundedPanel extends JPanel{private final Color fill,border;private final int radius,thick;RoundedPanel(Color fill,int radius,Color border,int thick){this.fill=fill;this.radius=radius;this.border=border;this.thick=thick;setOpaque(false);}protected void paintComponent(Graphics graphics){Graphics2D g=(Graphics2D)graphics.create();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.setColor(fill);g.fill(new RoundRectangle2D.Float(0,0,getWidth()-1,getHeight()-1,radius*2,radius*2));if(border!=null){g.setColor(border);g.setStroke(new BasicStroke(thick));g.draw(new RoundRectangle2D.Float(thick/2f,thick/2f,getWidth()-thick-1,getHeight()-thick-1,radius*2,radius*2));}g.dispose();super.paintComponent(graphics);}}
    private static final class ImagePlaceholder extends JComponent{private final int w,h,r;private final boolean circle;private BufferedImage image;ImagePlaceholder(int w,int h,int r,boolean circle,String path){this.w=w;this.h=h;this.r=r;this.circle=circle;setPreferredSize(new Dimension(w,h));setMinimumSize(new Dimension(w,h));setImage(path);}void setImage(String path){image=null;if(path!=null)try{if(path.startsWith("/")){try(InputStream in=getResource(path)){if(in!=null)image=ImageIO.read(in);}}else image=ImageIO.read(new File(path));}catch(Exception ignored){}repaint();}private InputStream getResource(String path){return getClass().getResourceAsStream(path);}
        protected void paintComponent(Graphics graphics){Graphics2D g=(Graphics2D)graphics.create();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);Shape clip=circle?new Ellipse2D.Float(0,0,getWidth(),getHeight()):new RoundRectangle2D.Float(0,0,getWidth(),getHeight(),r*2,r*2);g.setClip(clip);if(image==null){g.setColor(new Color(229,229,229));g.fill(clip);g.setColor(new Color(160,160,160));int x=getWidth()/2,y=getHeight()/2;g.drawRoundRect(x-13,y-9,26,19,4,4);g.drawOval(x-5,y-5,10,10);g.drawLine(x-13,y+6,x-5,y+1);g.drawLine(x+5,y+2,x+13,y+8);}else{double s=Math.max((double)getWidth()/image.getWidth(),(double)getHeight()/image.getHeight());int dw=(int)(image.getWidth()*s),dh=(int)(image.getHeight()*s);g.drawImage(image,(getWidth()-dw)/2,(getHeight()-dh)/2,dw,dh,null);}g.dispose();}}
    private static final class FoodPlace{final String name,cuisine,branch,cover;final List<FoodItem> items;FoodPlace(String n,String c,String b,String cover,List<FoodItem> i){name=n;cuisine=c;branch=b;this.cover=cover;items=i;}}
    private static final class FoodItem{final String name,description,category,image;final double price;FoodItem(String n,String d,String c,double p,String image){name=n;description=d;category=c;price=p;this.image=image;}}
    private static final class CartLine{final FoodItem item;int quantity;CartLine(FoodItem i,int q){item=i;quantity=q;}double total(){return item.price*quantity;}}
    private record PastOrder(String restaurant,String items,double total){String status(){return "Placed";}}
    private static final class Demo{static FoodItem f(String n,String d,String c,double p,String img){return new FoodItem(n,d,c,p,img);}static List<FoodPlace> menu(){return List.of(
            new FoodPlace("Jollibee","Filipino Â· Chicken","Makati City","/images/jollibee/Popular/1 - pc. Chickenjoy Solo.jpg",List.of(f("1-pc Chickenjoy Solo","Crispylicious and juicylicious fried chicken","Chicken Joy",99,"/images/jollibee/Popular/1 - pc. Chickenjoy Solo.jpg"),f("Chickenjoy Family Box","Crispy chicken for everyone","Family Plan",399,"/images/jollibee/Popular/4 â€“ pc. Chickenjoy Family Box Solo.jpg"),f("Yumburger"," langhap-sarap beef burger","Yum Burger",45,"/images/jollibee/Burgers/Yumburger Solo.jpg"),f("Jolly Spaghetti","Sweet-style sauce with hotdog","Jolly Spaghetti",65,"/images/jollibee/Jolly Spaghetti & Palabok/Jolly Spaghetti Solo.jpg"))),
            new FoodPlace("McDonald's","American Â· Fast food","Quezon City","/images/mcdo/Chicken/",List.of(f("Big Mac","Two beef patties, special sauce","Burgers",179,"/images/mcdo/Chicken/"),f("McChicken","Crispy chicken sandwich","Chicken",145,"/images/mcdo/Chicken/"),f("World Famous Fries","Golden, crispy fries","Sides",79,"/images/mcdo/World Famous Fries/"),f("McSpaghetti","Classic Filipino-style pasta","Pasta",99,"/images/mcdo/Pasta and Rice Bowls/"))),
            new FoodPlace("Mang Inasal","Filipino Â· Inasal","Pasig City","/images/mang inasal/Chicken Inasal/",List.of(f("Paa Large","Chicken inasal with rice","Chicken Inasal",149,"/images/mang inasal/Chicken Inasal/"),f("Pecho Large","Grilled chicken breast and wing","Chicken Inasal",169,"/images/mang inasal/Chicken Inasal/"),f("Pork BBQ","Grilled marinated pork skewers","Grilled Favorites",119,"/images/mang inasal/Grilled Favorites For Sharing/"),f("Halo-Halo","Shaved ice dessert with toppings","Dessert",79,"/images/mang inasal/Halo-Halo/"))));}}
}

