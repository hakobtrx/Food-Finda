package com.foodfinda.ui;

import com.foodfinda.map.MapSimulation;
import com.foodfinda.models.FoodOrder;
import com.foodfinda.models.Location;
import com.foodfinda.models.OrderStatus;
import com.formdev.flatlaf.FlatClientProperties;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;

/** FoodFinda desktop ordering UI. All UI is constructed on the Swing EDT. */
public final class MainWindow {
    private static final Color YELLOW=new Color(246,185,59), LIGHT_YELLOW=new Color(255,243,213), CANVAS=new Color(244,245,247), MAIN=new Color(248,249,251), INK=new Color(32,35,33), MUTED=new Color(112,118,114), BORDER=new Color(232,234,232), GREEN=new Color(42,91,67);
    private final JFrame frame=new JFrame("FoodFinda"); private final JPanel pages=new JPanel(new CardLayout()), sidebar=new JPanel(new BorderLayout(0,18)), nav=new JPanel();
    private final List<FoodPlace> restaurants=Demo.menu(); private final List<CartLine> cart=new ArrayList<>(); private final MapSimulation mapSimulation=new MapSimulation();
    private final Map<String,JButton> navButtons=new LinkedHashMap<>(); private String currentPage="Home",filterCategory="All",query="",restaurantQuery="",homeCategory="All";
    private FoodPlace selected=restaurants.get(0),cartRestaurant; private JLabel mapStatus; private JPanel menuRows,menuHero,menuPills,restaurantGrid,ordersPanel,checkoutSummary;
    private JLabel menuName,menuSubtitle; private SearchField homeSearch,restaurantSearch,menuSearch; private JPanel homeFeatured; private JScrollPane menuScroll;
    private JTextField customerName,customerPhone,deliveryAddress; private JTextArea deliveryNote; private JCheckBox urgent; private ButtonGroup paymentGroup; private String payment="Cash on delivery";
    private DeliveryMapPanel deliveryMapPanel; private boolean collapsed,ordersDirty=true;
    private String profileName="Alex Morgan",profileEmail="alex@example.com";

    public MainWindow(Object ignoredExistingApp){
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);frame.setMinimumSize(new Dimension(1180,740));frame.setSize(1360,860);frame.setLocationRelativeTo(null);
        JPanel background=new JPanel(new BorderLayout());background.setBackground(CANVAS);JPanel shell=new JPanel(new BorderLayout(0,0));shell.setBackground(CANVAS);shell.setBorder(new EmptyBorder(0,0,0,0));sidebar.setBackground(Color.WHITE);sidebar.setPreferredSize(new Dimension(236,0));sidebar.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0,0,0,1,BORDER),new EmptyBorder(24,16,18,16)));shell.add(sidebar,BorderLayout.WEST);pages.setBackground(MAIN);
        pages.add(buildHome(),"Home");pages.add(buildDashboard(),"Map");pages.add(buildRestaurants(),"Restaurants");pages.add(buildMenu(),"Menu");pages.add(buildCheckout(),"Checkout");pages.add(buildOrders(),"Orders");pages.add(buildSettings(),"Settings");
        mapSimulation.addChangeListener(()->{ordersDirty=true;if(currentPage.equals("Orders"))refreshOrders();});shell.add(pages,BorderLayout.CENTER);background.add(shell,BorderLayout.CENTER);frame.setContentPane(background);rebuildSidebar();showPage("Home");
    }
    public void setRestaurantSelectionHandler(Consumer<com.foodfinda.models.Restaurant> handler){}
    public void show(){frame.setVisible(true);}

    private void rebuildSidebar(){
        sidebar.removeAll();
        sidebar.setPreferredSize(new Dimension(collapsed?78:236,0));
        JPanel brand=new JPanel(new BorderLayout(8,0));brand.setOpaque(false);
        JPanel identity=vertical();identity.add(label(collapsed?"FF":"FOOD FINDA",collapsed?17:15,true,GREEN));
        if(!collapsed)identity.add(label("Fresh picks, delivered",11,false,MUTED));
        brand.add(identity,BorderLayout.CENTER);
        JButton fold=UiStyles.ghost(collapsed?"›":"‹","Collapse navigation");
        fold.addActionListener(e->{collapsed=!collapsed;rebuildSidebar();});brand.add(fold,BorderLayout.EAST);sidebar.add(brand,BorderLayout.NORTH);
        nav.setOpaque(false);nav.setBorder(new EmptyBorder(28,0,0,0));nav.setLayout(new BoxLayout(nav,BoxLayout.Y_AXIS));nav.removeAll();navButtons.clear();
        for(String name:List.of("Home","Restaurants","Orders","Map"))addNav(name);
        sidebar.add(nav,BorderLayout.CENTER);JPanel bottom=new JPanel(new BorderLayout());bottom.setOpaque(false);bottom.add(navButton("Settings"));sidebar.add(bottom,BorderLayout.SOUTH);sidebar.revalidate();sidebar.repaint();
    }
    private void addNav(String name){JButton b=navButton(name);nav.add(b);navButtons.put(name,b);}
    private JButton navButton(String name){
        String target=name;
        String text=collapsed?"":switch(name){case "Map"->"Delivery map";default->name;};
        JButton b=new JButton(text);b.setHorizontalAlignment(SwingConstants.LEFT);b.setFont(font(14,true));b.setBorder(new EmptyBorder(12,14,12,8));b.setMaximumSize(new Dimension(Integer.MAX_VALUE,48));b.setToolTipText(collapsed?name:null);b.getAccessibleContext().setAccessibleName(name);b.putClientProperty(FlatClientProperties.BUTTON_TYPE,"roundRect");
        boolean active=currentPage.equals(target)||(target.equals("Restaurants")&&currentPage.equals("Menu"));
        b.setIcon(new NavigationIcon(name,active?GREEN:MUTED));b.setIconTextGap(12);
        b.putClientProperty(FlatClientProperties.STYLE,"background: "+(active?"#FFF1CF":"#FFFFFF")+"; foreground: "+(active?"#2A5B43":"#555D58")+"; borderColor: "+(active?"#F6B93B":"#FFFFFF")+"; focusWidth: 0");
        b.addActionListener(e->showPage(target));return b;
    }
    private void showPage(String page){currentPage=page;((CardLayout)pages.getLayout()).show(pages,page);rebuildSidebar();if(page.equals("Orders")&&ordersDirty)refreshOrders();if(page.equals("Checkout"))refreshCheckout();}
    private JPanel page(String title,boolean search){
        JPanel root=new JPanel(new BorderLayout(0,22));root.setBackground(MAIN);root.setBorder(new EmptyBorder(25,30,26,30));
        JPanel header=new JPanel(new BorderLayout(18,0));header.setOpaque(false);JPanel heading=vertical();heading.add(label(title,27,true,INK));
        String subtitle=switch(title){case "Home"->"Find something delicious for today.";case "Restaurants"->"Browse local favorites and their menus.";case "Orders"->"Your recent orders and delivery updates.";case "Map"->"Follow the rider on the delivery grid.";case "Checkout"->"Review your order before placing it.";case "Restaurant"->"Explore the menu and customize your order.";default->"Your FoodFinda account and preferences.";};
        heading.add(label(subtitle,13,false,MUTED));header.add(heading,BorderLayout.WEST);
        if(search){SearchField f=new SearchField("Search "+title.toLowerCase(Locale.ROOT));f.setPreferredSize(new Dimension(320,44));header.add(f,BorderLayout.EAST);if(title.equals("Home"))homeSearch=f;if(title.equals("Restaurants"))restaurantSearch=f;}
        root.add(header,BorderLayout.NORTH);return root;
    }
    private JPanel buildHome(){
        JPanel page=page("Home",true);
        JPanel body=vertical();
        RoundedPanel hero=card(new Color(255,244,218),20);
        hero.setLayout(new BorderLayout(24,0));hero.setBorder(new EmptyBorder(22,28,22,20));
        JPanel copy=vertical();
        copy.add(label("A LITTLE JOY, DELIVERED",12,true,GREEN));
        copy.add(Box.createVerticalStrut(9));
        copy.add(label("<html>Good food,<br>good mood.</html>",25,true,INK));
        copy.add(Box.createVerticalStrut(8));
        copy.add(label("Find the dishes you love from local favorites.",14,false,MUTED));
        copy.add(Box.createVerticalStrut(17));
        JButton explore=UiStyles.primary("Explore restaurants");explore.setAlignmentX(Component.LEFT_ALIGNMENT);explore.addActionListener(e->{homeCategory="All";showPage("Restaurants");});copy.add(explore);
        hero.add(copy,BorderLayout.CENTER);
        hero.add(new FoodArt("Jollibee","Favorites",330,190,16,false,restaurants.get(0).cover),BorderLayout.EAST);
        hero.setPreferredSize(new Dimension(900,230));body.add(hero);body.add(Box.createVerticalStrut(27));
        JPanel categoryHeading=new JPanel(new BorderLayout());categoryHeading.setOpaque(false);
        categoryHeading.add(label("Browse by category",20,true,INK),BorderLayout.WEST);
        categoryHeading.add(label("Quick picks",12,true,MUTED),BorderLayout.EAST);body.add(categoryHeading);body.add(Box.createVerticalStrut(12));
        JPanel cats=new JPanel(new GridLayout(0,3,14,12));cats.setOpaque(false);
        for(String category:categories().stream().limit(6).toList()){
            RoundedPanel tile=card(Color.WHITE,15);tile.setLayout(new BorderLayout(11,0));tile.setBorder(new EmptyBorder(9,11,9,11));
            tile.add(new FoodArt(category,"",66,58,12,false),BorderLayout.WEST);tile.add(label(category,14,true,INK),BorderLayout.CENTER);
            tile.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));tile.addMouseListener(click(e->{homeCategory=category;restaurantQuery="";if(restaurantSearch!=null)restaurantSearch.setText("");showPage("Restaurants");refreshRestaurants();}));cats.add(tile);
        }
        cats.setPreferredSize(new Dimension(900,145));body.add(cats);body.add(Box.createVerticalStrut(27));
        JPanel restaurantsHeading=new JPanel(new BorderLayout());restaurantsHeading.setOpaque(false);
        restaurantsHeading.add(label("Popular restaurants",20,true,INK),BorderLayout.WEST);
        restaurantsHeading.add(label("See what’s cooking nearby",12,false,MUTED),BorderLayout.EAST);body.add(restaurantsHeading);body.add(Box.createVerticalStrut(12));
        homeFeatured=new JPanel(new GridLayout(1,2,16,0));homeFeatured.setOpaque(false);homeFeatured.setPreferredSize(new Dimension(900,410));homeFeatured.setMaximumSize(new Dimension(Integer.MAX_VALUE,410));body.add(homeFeatured);
        page.add(scroll(body),BorderLayout.CENTER);
        homeSearch.addDocumentListener(doc(this::refreshHomeSearch));
        homeSearch.addActionListener(e->{restaurantQuery=homeSearch.getText().trim();homeCategory="All";restaurantSearch.setText(restaurantQuery);showPage("Restaurants");refreshRestaurants();});
        refreshHomeSearch();return page;
    }
    private void refreshHomeSearch(){if(homeFeatured==null)return;homeFeatured.removeAll();String q=homeSearch.getText().trim().toLowerCase(Locale.ROOT);List<FoodPlace> found=restaurants.stream().filter(r->q.isBlank()||(r.name+" "+r.cuisine+" "+r.branch).toLowerCase(Locale.ROOT).contains(q)).limit(2).toList();if(found.isEmpty())homeFeatured.add(emptyState("No restaurants match your search","Clear search",()->homeSearch.setText("")));else found.forEach(r->homeFeatured.add(restaurantCard(r)));homeFeatured.revalidate();homeFeatured.repaint();}
    private JPanel buildDashboard(){JPanel p=page("Map",false);JPanel content=new JPanel(new BorderLayout(0,16));content.setOpaque(false);RoundedPanel mapCard=card(Color.WHITE,14);mapCard.setLayout(new BorderLayout(0,12));mapCard.setBorder(new EmptyBorder(18,20,18,20));JPanel header=new JPanel(new BorderLayout(12,0));header.setOpaque(false);JPanel heading=vertical();heading.add(label("Delivery map",20,true,INK));heading.add(label("Live grid delivery simulation",13,false,MUTED));header.add(heading,BorderLayout.WEST);RoundedPanel status=card(LIGHT_YELLOW,16);status.setBorder(new EmptyBorder(7,12,7,12));mapStatus=label("Paused · Tick 0",12,true,INK);status.add(mapStatus);header.add(status,BorderLayout.EAST);mapCard.add(header,BorderLayout.NORTH);deliveryMapPanel=new DeliveryMapPanel(mapSimulation);deliveryMapPanel.addStateListener(()->mapStatus.setText((deliveryMapPanel.isRunning()?"Running":"Paused")+" · Tick "+deliveryMapPanel.tickCount()));mapCard.add(deliveryMapPanel,BorderLayout.CENTER);content.add(mapCard);p.add(content,BorderLayout.CENTER);return p;}
    private JPanel buildRestaurants(){JPanel p=page("Restaurants",true);restaurantGrid=new JPanel(new GridLayout(0,2,18,18));restaurantGrid.setOpaque(false);JPanel content=new JPanel(new BorderLayout());content.setOpaque(false);content.setBorder(new EmptyBorder(12,0,0,0));content.add(scroll(restaurantGrid),BorderLayout.CENTER);p.add(content,BorderLayout.CENTER);restaurantSearch.addDocumentListener(doc(()->{restaurantQuery=restaurantSearch.getText().trim();homeCategory="All";refreshRestaurants();}));refreshRestaurants();return p;}
    private List<String> categories(){return restaurants.stream().flatMap(r->r.items.stream()).map(i->i.category).distinct().sorted(String.CASE_INSENSITIVE_ORDER).toList();}
    private void refreshRestaurants(){if(restaurantGrid==null)return;restaurantGrid.removeAll();String q=restaurantQuery.toLowerCase(Locale.ROOT);List<FoodPlace> matches=restaurants.stream().filter(r->(homeCategory.equals("All")||r.items.stream().anyMatch(i->i.category.equalsIgnoreCase(homeCategory)))&&(q.isBlank()||(r.name+" "+r.cuisine+" "+r.branch).toLowerCase(Locale.ROOT).contains(q))).toList();if(matches.isEmpty()){JPanel empty=emptyState("No restaurants match your search","Clear search",()->{restaurantQuery="";homeCategory="All";if(restaurantSearch!=null)restaurantSearch.setText("");if(homeSearch!=null)homeSearch.setText("");refreshRestaurants();});restaurantGrid.setLayout(new BorderLayout());restaurantGrid.add(empty); }else{restaurantGrid.setLayout(new GridLayout(0,2,18,18));matches.forEach(r->restaurantGrid.add(restaurantCard(r)));}restaurantGrid.revalidate();restaurantGrid.repaint();}
    private JPanel restaurantCard(FoodPlace place){
        RoundedPanel card=card(Color.WHITE,17);card.setLayout(new BorderLayout(0,7));card.setBorder(new EmptyBorder(10,10,12,10));
        BannerComposition banner=new BannerComposition(place);card.add(banner,BorderLayout.NORTH);
        JPanel details=vertical();details.setBorder(new EmptyBorder(0,6,0,6));
        details.add(label(place.name,18,true,INK));
        details.add(label(place.cuisine,12,true,MUTED));
        JPanel facts=new JPanel(new FlowLayout(FlowLayout.LEFT,13,12));facts.setOpaque(false);
        facts.add(metadataItem("star",String.valueOf(place.rating)));
        facts.add(metadataItem("clock",place.eta.replace(" min"," mins")));
        facts.add(metadataItem("pin",place.branch));
        details.add(facts);card.add(details,BorderLayout.CENTER);card.setMaximumSize(new Dimension(Integer.MAX_VALUE,340));
        MouseAdapter openMenu=new MouseAdapter(){@Override public void mouseClicked(MouseEvent e){selectRestaurant(place);}};
        addClickListenerRecursively(card,openMenu);
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        card.addMouseListener(new MouseAdapter(){@Override public void mouseEntered(MouseEvent e){card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(YELLOW,2),new EmptyBorder(8,8,10,8)));}@Override public void mouseExited(MouseEvent e){card.setBorder(new EmptyBorder(10,10,12,10));}});
        return card;
    }
    private JLabel metadataItem(String icon,String text){JLabel item=label(text,11,true,MUTED);item.setIcon(new MetadataIcon(icon));item.setIconTextGap(5);return item;}
    private void addClickListenerRecursively(Component component,MouseListener listener){component.addMouseListener(listener);if(component instanceof Container container)for(Component child:container.getComponents())addClickListenerRecursively(child,listener);}
    private JLabel infoChip(String text){JLabel chip=label(text,11,true,GREEN);chip.setOpaque(true);chip.setBackground(new Color(241,246,241));chip.setBorder(new EmptyBorder(5,9,5,9));return chip;}
    private void selectRestaurant(FoodPlace place){selected=place;filterCategory="All";query="";if(menuSearch!=null)menuSearch.setText("");refreshMenuHeader();refreshMenu();showPage("Menu");if(menuScroll!=null)menuScroll.getVerticalScrollBar().setValue(0);}

    private JPanel buildMenu(){JPanel p=page("Restaurant",false);JPanel body=vertical();JButton back=UiStyles.ghost("‹  Restaurants","Back to restaurants");back.setAlignmentX(Component.LEFT_ALIGNMENT);back.addActionListener(e->showPage("Restaurants"));body.add(back);body.add(Box.createVerticalStrut(8));menuHero=card(Color.WHITE,12);menuHero.setLayout(new BorderLayout(14,8));menuHero.setBorder(new EmptyBorder(16,18,16,18));FoodArt heroArt=new FoodArt("","",100,84,16,false);menuHero.add(heroArt,BorderLayout.WEST);JPanel head=vertical();menuName=label("",22,true,INK);menuSubtitle=label("",13,false,MUTED);head.add(menuName);head.add(menuSubtitle);menuPills=new JPanel(new FlowLayout(FlowLayout.LEFT,7,9));menuPills.setOpaque(false);head.add(menuPills);menuHero.add(head);body.add(menuHero);body.add(Box.createVerticalStrut(14));RoundedPanel products=card(Color.WHITE,12);products.setLayout(new BorderLayout(0,10));products.setBorder(new EmptyBorder(16,16,16,16));JPanel tools=new JPanel(new BorderLayout());tools.setOpaque(false);JButton cartBtn=UiStyles.secondary("Cart (0)");cartBtn.addActionListener(e->showCart());tools.add(cartBtn,BorderLayout.WEST);menuSearch=new SearchField("Search menu");menuSearch.setPreferredSize(new Dimension(250,40));menuSearch.addDocumentListener(doc(()->{query=menuSearch.getText().trim();refreshMenu();}));tools.add(menuSearch,BorderLayout.EAST);products.add(tools,BorderLayout.NORTH);menuRows=vertical();products.add(menuRows,BorderLayout.CENTER);body.add(products);menuScroll=new JScrollPane(body);menuScroll.setBorder(null);menuScroll.getViewport().setBackground(MAIN);menuScroll.getVerticalScrollBar().setUnitIncrement(18);menuScroll.putClientProperty("JScrollPane.smoothScrolling",true);p.add(menuScroll,BorderLayout.CENTER);refreshMenuHeader();refreshMenu();return p;}
    private void refreshMenuHeader(){if(menuName==null)return;menuName.setText(selected.name);menuSubtitle.setText(selected.cuisine+" · "+selected.branch+" · "+selected.eta);((FoodArt)menuHero.getComponent(0)).setFood(selected.name,selected.cuisine,selected.cover);menuPills.removeAll();List<String> cats=new ArrayList<>();cats.add("All");selected.items.stream().map(i->i.category).distinct().sorted(String.CASE_INSENSITIVE_ORDER).forEach(cats::add);if(!cats.contains(filterCategory))filterCategory="All";for(String c:cats){JButton b=UiStyles.pill(c,c.equals(filterCategory));b.addActionListener(e->{filterCategory=c;refreshMenuHeader();refreshMenu();});menuPills.add(b);}menuPills.revalidate();menuPills.repaint();}
    private void refreshMenu(){if(menuRows==null)return;menuRows.removeAll();List<FoodItem> items=selected.items.stream().filter(i->filterCategory.equals("All")||i.category.equalsIgnoreCase(filterCategory)).filter(i->query.isBlank()||i.name.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))).toList();if(items.isEmpty())menuRows.add(emptyState("No items match your filter","Reset filters",()->{filterCategory="All";query="";if(menuSearch!=null)menuSearch.setText("");refreshMenuHeader();refreshMenu();}));else for(FoodItem item:items){JPanel row=menuRow(item);row.addMouseListener(click(e->showItemDialog(item)));menuRows.add(row);menuRows.add(Box.createVerticalStrut(9));}JButton cartButton=findCartButton();if(cartButton!=null)cartButton.setText("Cart ("+cart.size()+")");menuRows.revalidate();menuRows.repaint();}
    private JButton findCartButton(){if(menuRows==null)return null;Container p=menuRows.getParent();while(p!=null&&!(p instanceof JPanel))p=p.getParent();if(p instanceof JPanel panel){for(Component c:panel.getComponents())if(c instanceof JPanel tools)for(Component cc:tools.getComponents())if(cc instanceof JButton b&&b.getText().startsWith("Cart"))return b;}return null;}
    private JPanel menuRow(FoodItem item){
        RoundedPanel row=card(Color.WHITE,14);row.setLayout(new BorderLayout(14,0));row.setBorder(new EmptyBorder(10,12,10,12));
        row.add(new FoodArt(selected.name,item.category,92,86,11,false,item.image),BorderLayout.WEST);
        JPanel info=vertical();info.add(label(item.name,15,true,INK));info.add(label(item.description,12,false,MUTED));
        info.add(Box.createVerticalStrut(4));JPanel foot=new JPanel(new FlowLayout(FlowLayout.LEFT,7,0));foot.setOpaque(false);foot.add(infoChip(item.category));foot.add(label(money(item.price),14,true,INK));info.add(foot);row.add(info,BorderLayout.CENTER);
        JButton add=UiStyles.primary("Add +");add.addActionListener(e->addToCart(item,1));row.add(add,BorderLayout.EAST);row.setMaximumSize(new Dimension(Integer.MAX_VALUE,112));
        row.addMouseListener(new MouseAdapter(){@Override public void mouseEntered(MouseEvent e){row.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(YELLOW,1),new EmptyBorder(9,11,9,11)));}@Override public void mouseExited(MouseEvent e){row.setBorder(new EmptyBorder(10,12,10,12));}});
        return row;
    }
    private JPanel buildCheckout(){JPanel p=page("Checkout",false);JPanel columns=new JPanel(new GridLayout(1,2,18,0));columns.setOpaque(false);JPanel left=vertical();RoundedPanel details=card(Color.WHITE,12);details.setLayout(new GridLayout(0,2,10,8));details.setBorder(new EmptyBorder(16,16,16,16));customerName=new JTextField(profileName);customerPhone=new JTextField("09175550101");deliveryAddress=new JTextField("123 Sampaguita Street, Quezon City");deliveryNote=new JTextArea(3,20);deliveryNote.setLineWrap(true);deliveryNote.setWrapStyleWord(true);addField(details,"Full name",customerName);addField(details,"Phone",customerPhone);addField(details,"Delivery address",deliveryAddress);details.add(label("Note",13,true,INK));details.add(new JScrollPane(deliveryNote));left.add(details);left.add(Box.createVerticalStrut(12));RoundedPanel pay=card(Color.WHITE,12);pay.setLayout(new BoxLayout(pay,BoxLayout.Y_AXIS));pay.setBorder(new EmptyBorder(15,16,15,16));pay.add(label("Payment method",17,true,INK));paymentGroup=new ButtonGroup();for(String method:List.of("Cash on delivery","GCash","Paymaya")){JRadioButton rb=new JRadioButton(method);rb.setOpaque(false);rb.setSelected(method.equals(payment));rb.getAccessibleContext().setAccessibleName(method);rb.setToolTipText("Choose payment display method");rb.addActionListener(e->{payment=method;refreshCheckout();});paymentGroup.add(rb);pay.add(rb);}urgent=new JCheckBox("Urgent delivery");urgent.setOpaque(false);urgent.setToolTipText("Request priority dispatch");pay.add(urgent);left.add(pay);checkoutSummary=vertical();RoundedPanel summary=card(Color.WHITE,12);summary.setLayout(new BorderLayout());summary.setBorder(new EmptyBorder(16,16,16,16));summary.add(checkoutSummary);columns.add(left);columns.add(summary);p.add(scroll(columns),BorderLayout.CENTER);DocumentListener live=doc(this::refreshCheckout);customerName.getDocument().addDocumentListener(live);customerPhone.getDocument().addDocumentListener(live);deliveryAddress.getDocument().addDocumentListener(live);deliveryNote.getDocument().addDocumentListener(live);urgent.addActionListener(e->refreshCheckout());return p;}
    private void addField(JPanel panel,String name,JComponent field){panel.add(label(name,13,true,INK));field.setPreferredSize(new Dimension(180,38));field.getAccessibleContext().setAccessibleName(name);field.setToolTipText(name);panel.add(field);}
    private void refreshCheckout(){if(checkoutSummary==null||customerName==null)return;checkoutSummary.removeAll();FoodPlace place=cartRestaurant;checkoutSummary.add(label("Order summary",19,true,INK));checkoutSummary.add(label(place==null?"Choose items from a restaurant":place.name,14,false,MUTED));checkoutSummary.add(Box.createVerticalStrut(12));for(CartLine line:cart)checkoutSummary.add(label(line.quantity+" × "+line.item.name+(line.customization.isBlank()?"":" ("+line.customization+")")+"   "+money(line.total()),14,false,INK));if(cart.isEmpty())checkoutSummary.add(label("Your cart is empty.",13,false,MUTED));double subtotal=subtotal(),fee=place==null?0:place.deliveryFee;checkoutSummary.add(Box.createVerticalStrut(12));checkoutSummary.add(label("Subtotal  "+money(subtotal),14,false,INK));checkoutSummary.add(label("Delivery fee  "+money(fee),14,false,INK));checkoutSummary.add(label("Total  "+money(subtotal+fee),18,true,INK));checkoutSummary.add(label("Deliver to: "+deliveryAddress.getText(),13,false,MUTED));checkoutSummary.add(label("Contact: "+customerPhone.getText(),13,false,MUTED));checkoutSummary.add(label("Payment: "+payment,13,false,MUTED));checkoutSummary.add(label("Urgent: "+(urgent!=null&&urgent.isSelected()?"Yes":"No"),13,false,MUTED));JButton placeOrder=UiStyles.primary("Place order");placeOrder.setEnabled(!cart.isEmpty());placeOrder.setAlignmentX(Component.LEFT_ALIGNMENT);placeOrder.addActionListener(e->placeOrder());checkoutSummary.add(Box.createVerticalStrut(14));checkoutSummary.add(placeOrder);JButton cancel=UiStyles.secondary("Back to cart");cancel.setAlignmentX(Component.LEFT_ALIGNMENT);cancel.addActionListener(e->showCart());checkoutSummary.add(Box.createVerticalStrut(8));checkoutSummary.add(cancel);checkoutSummary.revalidate();checkoutSummary.repaint();}

    private JPanel buildOrders(){JPanel p=page("Orders",false);ordersPanel=vertical();p.add(scroll(ordersPanel),BorderLayout.CENTER);refreshOrders();return p;}
    private void refreshOrders(){if(ordersPanel==null)return;ordersDirty=false;ordersPanel.removeAll();List<FoodOrder> orders=new ArrayList<>(mapSimulation.orders());orders.sort(Comparator.comparingInt(FoodOrder::getId).reversed());if(orders.isEmpty()){ordersPanel.add(emptyState("No orders yet","Browse restaurants",()->showPage("Restaurants")));}else for(FoodOrder order:orders){RoundedPanel c=card(Color.WHITE,12);c.setLayout(new BorderLayout(12,8));c.setBorder(new EmptyBorder(16,18,16,18));JPanel info=vertical();info.add(label("Order #"+order.getId()+" · "+order.getRestaurant().name(),18,true,INK));info.add(label(order.getItem(),13,false,MUTED));info.add(label("Customer: "+order.getCustomerName()+" · Transaction total: "+money(order.getTotal()),13,false,INK));info.add(label("Payment: "+order.getPaymentMethod()+" · Address: "+order.getDeliveryAddress()+" · Drop-off: "+order.getDeliveryLocation(),13,false,MUTED));String rider=order.getRider()==null?"Not assigned":order.getRider().getName();int remaining=mapSimulation.riders().stream().filter(r->r.currentOrder()==order).mapToInt(r->Math.max(0,r.path().size()-r.pathIndex())).findFirst().orElse(0);info.add(label("Rider: "+rider+(order.getRider()==null?"":" · "+remaining+" cells remaining"),13,false,MUTED));c.add(info,BorderLayout.CENTER);JPanel actions=new JPanel();actions.setOpaque(false);actions.setLayout(new BoxLayout(actions,BoxLayout.Y_AXIS));JLabel status=label(statusName(order.getStatus()),12,true,INK);status.setBorder(new EmptyBorder(6,9,6,9));status.setOpaque(true);status.setBackground(order.getStatus()==OrderStatus.DELIVERED?new Color(220,240,224):order.getStatus()==OrderStatus.CANCELLED?new Color(245,225,225):LIGHT_YELLOW);actions.add(status);JButton detail=UiStyles.secondary("Details / receipt");detail.addActionListener(e->showOrderDetails(order));actions.add(Box.createVerticalStrut(8));actions.add(detail);if(order.getStatus()!=OrderStatus.DELIVERED&&order.getStatus()!=OrderStatus.CANCELLED){JButton track=UiStyles.primary("Track on map");track.addActionListener(e->{showPage("Map");deliveryMapPanel.start();});actions.add(Box.createVerticalStrut(8));actions.add(track);if(order.getStatus()!=OrderStatus.OUT_FOR_DELIVERY){JButton cancel=UiStyles.ghost("Cancel order","Cancel before rider pickup");cancel.addActionListener(e->{int answer=JOptionPane.showConfirmDialog(frame,"Cancel order #"+order.getId()+"?","Cancel order",JOptionPane.YES_NO_OPTION);if(answer==JOptionPane.YES_OPTION)mapSimulation.cancelOrder(order.getId());});actions.add(Box.createVerticalStrut(5));actions.add(cancel);}}c.add(actions,BorderLayout.EAST);ordersPanel.add(c);ordersPanel.add(Box.createVerticalStrut(12));}ordersPanel.revalidate();ordersPanel.repaint();}
    private String statusName(OrderStatus status){return switch(status){case PLACED->"Order placed";case CONFIRMED->"Order confirmed";case OUT_FOR_DELIVERY->"Out for delivery";case DELIVERED->"Delivered";case CANCELLED->"Cancelled";};}
    private void showOrderDetails(FoodOrder o){JOptionPane.showMessageDialog(frame,"FOODFINDA · ORDER RECEIPT\nReceipt / transaction #"+o.getId()+"\nPlaced: "+o.getPlacedAt()+"\nRestaurant: "+o.getRestaurant().name()+"\nItems: "+o.getItem()+"\nCustomer: "+o.getCustomerName()+"\nPhone: "+o.getCustomerPhone()+"\nDelivery address: "+o.getDeliveryAddress()+"\nDelivery note: "+o.getDeliveryNote()+"\nDrop-off: "+o.getDeliveryLocation()+"\nAmount paid / due: "+money(o.getTotal())+"\nPayment method: "+o.getPaymentMethod()+"\nCurrent status: "+statusName(o.getStatus()),"Order receipt",JOptionPane.INFORMATION_MESSAGE);}

    private JPanel buildSettings(){JPanel p=page("Settings",false);JPanel inner=vertical();inner.add(label("Settings",26,true,INK));inner.add(Box.createVerticalStrut(12));inner.add(settingsCard("Your account",profileName+" · "+profileEmail,"Profile details are stored for this session."));inner.add(settingsCard("Order settings","Payment methods are selected at checkout.","Orders are kept in memory."));inner.add(settingsCard("Notifications","Order status updates appear on the Orders page.","No notification toggle is active."));inner.add(settingsCard("Appearance","Light theme (FlatLaf)","A clear, consistent light theme across FoodFinda."));p.add(scroll(inner),BorderLayout.CENTER);return p;}
    private JPanel settingsCard(String title,String a,String b){RoundedPanel c=card(Color.WHITE,12);c.setLayout(new BoxLayout(c,BoxLayout.Y_AXIS));c.setBorder(new EmptyBorder(16,18,16,18));c.add(label(title,18,true,INK));c.add(Box.createVerticalStrut(8));c.add(label(a,14,false,INK));c.add(label(b,13,false,MUTED));c.setMaximumSize(new Dimension(Integer.MAX_VALUE,125));return c;}

    private void addToCart(FoodItem item,int quantity){addToCart(item,quantity,"Regular",0,List.of());}
    private void addToCart(FoodItem item,int quantity,String size,double sizeExtra,List<String> addOns){if(cartRestaurant!=null&&cartRestaurant!=selected&&!cart.isEmpty()){int answer=JOptionPane.showConfirmDialog(frame,"Clear the cart and start a new order from "+selected.name+"?","Change restaurant",JOptionPane.YES_NO_OPTION);if(answer!=JOptionPane.YES_OPTION)return;cart.clear();}cartRestaurant=selected;String customization=(size.equals("Regular")&&addOns.isEmpty())?"":size+(addOns.isEmpty()?"":" · "+String.join(", ",addOns));CartLine line=cart.stream().filter(x->x.item==item&&x.customization.equals(customization)).findFirst().orElse(null);if(line==null)cart.add(new CartLine(item,quantity,customization,item.price+sizeExtra+addOns.size()*20));else line.quantity+=quantity;refreshCartState();}
    private void refreshCartState(){if(cart.isEmpty())cartRestaurant=null;refreshMenu();refreshCheckout();rebuildSidebar();}
    private void showItemDialog(FoodItem item){JDialog d=new JDialog(frame,true);d.setTitle(item.name);JPanel content=new JPanel(new BorderLayout(12,12));content.setBorder(new EmptyBorder(16,16,16,16));content.add(new FoodArt(selected.name,item.category,350,180,14,false,item.image),BorderLayout.NORTH);JPanel mid=vertical();mid.add(label(item.name,22,true,INK));mid.add(label(item.description,13,false,MUTED));JComboBox<String> size=new JComboBox<>(new String[]{"Regular","Large (+PHP 30)","Family (+PHP 60)"});size.setBorder(BorderFactory.createTitledBorder("Size"));mid.add(size);JPanel extras=new JPanel();extras.setOpaque(false);extras.setLayout(new BoxLayout(extras,BoxLayout.Y_AXIS));extras.setBorder(BorderFactory.createTitledBorder("Add-ons (+PHP 20 each)"));List<JCheckBox> toppings=new ArrayList<>();for(String option:List.of("Extra cheese","Extra sauce","Add egg")){JCheckBox cb=new JCheckBox(option);cb.setOpaque(false);toppings.add(cb);extras.add(cb);}mid.add(extras);JSpinner qty=new JSpinner(new SpinnerNumberModel(1,1,99,1));qty.setBorder(BorderFactory.createTitledBorder("Quantity"));mid.add(qty);JLabel price=label("From "+money(item.price),14,true,INK);mid.add(price);size.addActionListener(e->{int idx=size.getSelectedIndex();price.setText("From "+money(item.price+(idx==1?30:idx==2?60:0)));});content.add(new JScrollPane(mid),BorderLayout.CENTER);JButton add=UiStyles.primary("Add to cart");add.addActionListener(e->{int idx=size.getSelectedIndex();double extra=idx==1?30:idx==2?60:0;List<String> chosen=toppings.stream().filter(JCheckBox::isSelected).map(JCheckBox::getText).toList();addToCart(item,(Integer)qty.getValue(),idx==0?"Regular":idx==1?"Large":"Family",extra,chosen);d.dispose();});content.add(add,BorderLayout.SOUTH);d.setContentPane(content);d.setSize(440,640);d.setLocationRelativeTo(frame);d.setVisible(true);}
    private void showCart(){JDialog d=new JDialog(frame,true);d.setTitle("Your cart");JPanel content=vertical();content.setBorder(new EmptyBorder(18,20,18,20));JPanel rows=vertical();JLabel heading=label("Your cart",22,true,INK),restaurantLabel=label(cartRestaurant==null?"No restaurant selected":cartRestaurant.name,14,false,MUTED),subtotalLabel=label("Subtotal  "+money(subtotal()),16,true,INK);JButton checkout=UiStyles.primary("Go to checkout");checkout.setEnabled(!cart.isEmpty());JButton clear=UiStyles.ghost("Clear cart","Remove all items from your cart");Runnable[] refresh={null};refresh[0]=()->{rows.removeAll();for(CartLine line:new ArrayList<>(cart)){RoundedPanel row=card(new Color(250,250,249),10);row.setLayout(new BorderLayout(8,0));row.setBorder(new EmptyBorder(8,10,8,10));row.add(label(line.item.name+(line.customization.isBlank()?"":" ("+line.customization+")")+"  ·  "+money(line.total()),14,true,INK),BorderLayout.CENTER);JPanel controls=new JPanel(new FlowLayout(FlowLayout.RIGHT,5,0));JButton minus=UiStyles.secondary("−"),plus=UiStyles.secondary("+");minus.addActionListener(e->{if(line.quantity>1)line.quantity--;else cart.remove(line);refreshCartState();refresh[0].run();});plus.addActionListener(e->{line.quantity++;refreshCartState();refresh[0].run();});JButton remove=UiStyles.ghost("Remove","Remove item");remove.addActionListener(e->{cart.remove(line);refreshCartState();refresh[0].run();});controls.add(minus);controls.add(label(""+line.quantity,13,true,INK));controls.add(plus);controls.add(remove);row.add(controls,BorderLayout.EAST);rows.add(row);}restaurantLabel.setText(cartRestaurant==null?"No restaurant selected":cartRestaurant.name);subtotalLabel.setText("Subtotal  "+money(subtotal()));checkout.setEnabled(!cart.isEmpty());rows.revalidate();rows.repaint();};content.add(heading);content.add(restaurantLabel);content.add(rows);content.add(subtotalLabel);clear.addActionListener(e->{cart.clear();refreshCartState();refresh[0].run();});content.add(clear);checkout.addActionListener(e->{d.dispose();showPage("Checkout");});content.add(checkout);refresh[0].run();d.setContentPane(new JScrollPane(content));d.setSize(570,520);d.setLocationRelativeTo(frame);d.setVisible(true);}
    private void placeOrder(){if(cart.isEmpty()){JOptionPane.showMessageDialog(frame,"Add an item before placing your order.");return;}String name=customerName.getText().trim(),phone=customerPhone.getText().trim(),address=deliveryAddress.getText().trim();long digits=phone.chars().filter(Character::isDigit).count();if(name.isBlank()||phone.isBlank()||address.isBlank()||digits<7){JOptionPane.showMessageDialog(frame,"Enter your name, a valid phone number (at least 7 digits), and delivery address.","Check delivery details",JOptionPane.WARNING_MESSAGE);return;}FoodPlace place=cartRestaurant;if(place==null||!mapSimulation.restaurantNames().contains(place.name)){JOptionPane.showMessageDialog(frame,"The selected restaurant is unavailable in the delivery map.","Could not place order",JOptionPane.ERROR_MESSAGE);return;}String items=cart.stream().map(x->x.quantity+"x "+x.item.name+(x.customization.isBlank()?"":" ["+x.customization+"]")).reduce((a,b)->a+", "+b).orElse("");double total=subtotal()+place.deliveryFee;try{Location dropoff=mapSimulation.nextValidDropoff(place.name);FoodOrder order=mapSimulation.placeOrder(name,place.name,items,dropoff,urgent.isSelected());order.setTotal(total);order.setPaymentMethod(payment);order.setDeliveryAddress(address);order.setCustomerPhone(phone);order.setDeliveryNote(deliveryNote.getText());cart.clear();cartRestaurant=null;refreshCartState();showOrderDetails(order);showPage("Orders");refreshOrders();}catch(RuntimeException ex){JOptionPane.showMessageDialog(frame,ex.getMessage(),"Could not place order",JOptionPane.ERROR_MESSAGE);}}

    private JPanel emptyState(String text,String action,Runnable callback){JPanel p=new JPanel();p.setOpaque(false);p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));JLabel message=label(text,16,true,MUTED);message.setAlignmentX(Component.CENTER_ALIGNMENT);p.add(Box.createVerticalStrut(28));p.add(message);JButton b=UiStyles.secondary(action);b.setAlignmentX(Component.CENTER_ALIGNMENT);b.addActionListener(e->callback.run());p.add(Box.createVerticalStrut(12));p.add(b);return p;}
    private static JPanel vertical(){JPanel p=new JPanel();p.setOpaque(false);p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));return p;}
    private static RoundedPanel card(Color color,int radius){return UiStyles.card(color,radius);}
    private static JPanel scroll(JComponent c){JScrollPane s=new JScrollPane(c);s.setBorder(null);s.getViewport().setBackground(MAIN);s.getVerticalScrollBar().setUnitIncrement(18);s.putClientProperty("JScrollPane.smoothScrolling",true);JPanel wrap=new JPanel(new BorderLayout());wrap.setOpaque(false);wrap.add(s);return wrap;}
    private static JLabel label(String text,int size,boolean bold,Color color){JLabel l=new JLabel(text);l.setFont(font(size,bold));l.setForeground(color);return l;}
    private static Font font(int size,boolean bold){return new Font("Poppins",bold?Font.BOLD:Font.PLAIN,size);}
    private static String money(double amount){NumberFormat f=NumberFormat.getNumberInstance(Locale.US);f.setMinimumFractionDigits(2);f.setMaximumFractionDigits(2);return "PHP "+f.format(amount);}
    private double subtotal(){return cart.stream().mapToDouble(CartLine::total).sum();}
    private static MouseAdapter click(Consumer<MouseEvent> action){return new MouseAdapter(){@Override public void mouseClicked(MouseEvent e){action.accept(e);}};}
    private static DocumentListener doc(Runnable r){return new DocumentListener(){@Override public void insertUpdate(DocumentEvent e){r.run();}@Override public void removeUpdate(DocumentEvent e){r.run();}@Override public void changedUpdate(DocumentEvent e){r.run();}};}

    private static final class SearchField extends JPanel{private final JTextField field;SearchField(String placeholder){field=UiStyles.searchField(placeholder);setLayout(new BorderLayout(6,0));setBackground(Color.WHITE);setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER),new EmptyBorder(5,12,5,10)));field.setBorder(null);field.setOpaque(false);field.setPreferredSize(new Dimension(230,30));add(field,BorderLayout.CENTER);add(new JLabel(UiStyles.searchIcon()),BorderLayout.EAST);}String getText(){return field.getText();}void setText(String text){field.setText(text);}void addDocumentListener(DocumentListener listener){field.getDocument().addDocumentListener(listener);}void addActionListener(ActionListener listener){field.addActionListener(listener);}}
    private static final class BannerComposition extends JPanel{
        private final FoodArt art;private final BrandBadge badge;
        BannerComposition(FoodPlace place){setLayout(null);setOpaque(false);setPreferredSize(new Dimension(480,200));art=new FoodArt(place.name,place.cuisine,480,170,14,false,place.cover);badge=new BrandBadge(place.name);add(art);add(badge);}
        @Override public void doLayout(){art.setBounds(0,0,getWidth(),172);int size=74;badge.setBounds(getWidth()-size-8,126,size,size);setComponentZOrder(badge,0);setComponentZOrder(art,1);}
    }
    private static final class BrandBadge extends JComponent{
        private static final Map<String,BufferedImage> LOGOS=new HashMap<>();
        private final String name;BrandBadge(String name){this.name=name;setOpaque(false);}
        private BufferedImage logo(){return LOGOS.computeIfAbsent(name,key->{String path=switch(key){case "Jollibee"->"/images/icon/Jollibee Icon.jpg";case "McDonald's"->"/images/icon/McDonalds Icon.png";case "Mang Inasal"->"/images/icon/Mang Inasal Icon.png";default->null;};if(path==null)return null;try(InputStream in=BrandBadge.class.getResourceAsStream(path)){return in==null?null:ImageIO.read(in);}catch(Exception ex){return null;}});}
        @Override protected void paintComponent(Graphics graphics){Graphics2D g=(Graphics2D)graphics.create();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);int d=Math.min(getWidth(),getHeight())-4;g.setColor(new Color(0,0,0,24));g.fillOval(3,4,d,d);g.setColor(Color.WHITE);g.fillOval(1,1,d,d);BufferedImage logo=logo();if(logo!=null){g.clip(new Ellipse2D.Float(1,1,d,d));g.drawImage(logo,1,1,d,d,null);}g.setClip(null);g.setColor(new Color(238,238,238));g.drawOval(1,1,d,d);g.dispose();}
    }
    private static final class MetadataIcon implements Icon{
        private final String type;MetadataIcon(String type){this.type=type;}
        @Override public int getIconWidth(){return 13;}@Override public int getIconHeight(){return 13;}
        @Override public void paintIcon(Component component,Graphics graphics,int x,int y){Graphics2D g=(Graphics2D)graphics.create();g.translate(x,y);g.setColor(YELLOW);g.setStroke(new BasicStroke(1.5f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
            switch(type){case "star"->{Path2D star=new Path2D.Float();for(int i=0;i<10;i++){double a=-Math.PI/2+i*Math.PI/5;double r=i%2==0?5.5:2.4;double px=6.5+Math.cos(a)*r,py=6.5+Math.sin(a)*r;if(i==0)star.moveTo(px,py);else star.lineTo(px,py);}star.closePath();g.fill(star);}case "clock"->{g.fillOval(1,1,11,11);g.setColor(Color.WHITE);g.drawLine(6,3,6,6);g.drawLine(6,6,9,8);}default->{g.fillOval(2,1,9,9);g.setColor(Color.WHITE);g.fillOval(5,4,3,3);g.setColor(YELLOW);g.fillPolygon(new int[]{3,10,6},new int[]{7,7,13},3);}}
            g.dispose();}
    }
    private static final class NavigationIcon implements Icon{
        private final String type;private final Color color;
        NavigationIcon(String type,Color color){this.type=type;this.color=color;}
        @Override public int getIconWidth(){return 18;}
        @Override public int getIconHeight(){return 18;}
        @Override public void paintIcon(Component component,Graphics graphics,int x,int y){
            Graphics2D g=(Graphics2D)graphics.create();g.translate(x,y);g.setColor(color);g.setStroke(new BasicStroke(1.7f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
            switch(type){
                case "Home"->{g.drawLine(2,8,9,2);g.drawLine(9,2,16,8);g.drawRoundRect(4,7,10,9,2,2);g.drawLine(8,16,8,11);}
                case "Restaurants"->{g.drawRoundRect(2,2,14,14,2,2);g.drawLine(5,6,13,6);g.drawLine(5,9,13,9);g.drawLine(5,12,11,12);}
                case "Orders"->{g.drawRoundRect(3,2,12,14,2,2);g.drawLine(6,6,12,6);g.drawLine(6,9,12,9);g.drawLine(6,12,10,12);}
                case "Map"->{g.drawLine(2,4,6,2);g.drawLine(6,2,12,4);g.drawLine(12,4,16,2);g.drawLine(2,4,2,15);g.drawLine(2,15,6,13);g.drawLine(6,13,12,15);g.drawLine(12,15,16,13);g.drawLine(16,2,16,13);g.drawLine(6,2,6,13);g.drawLine(12,4,12,15);}
                case "Settings"->{g.drawOval(4,4,10,10);g.fillOval(7,7,4,4);for(int a=0;a<8;a++){double t=a*Math.PI/4;int x1=(int)Math.round(9+6*Math.cos(t)),y1=(int)Math.round(9+6*Math.sin(t)),x2=(int)Math.round(9+8*Math.cos(t)),y2=(int)Math.round(9+8*Math.sin(t));g.drawLine(x1,y1,x2,y2);}}
                default->g.drawOval(4,4,10,10);
            }
            g.dispose();
        }
    }
    static final class RoundedPanel extends JPanel{private final Color fill,border;private final int radius,thick;RoundedPanel(Color fill,int radius,Color border,int thick){this.fill=fill;this.radius=radius;this.border=border;this.thick=thick;setOpaque(false);}@Override protected void paintComponent(Graphics graphics){super.paintComponent(graphics);Graphics2D g=(Graphics2D)graphics.create();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.setColor(fill);g.fill(new RoundRectangle2D.Float(0,0,getWidth()-1,getHeight()-1,radius*2,radius*2));if(border!=null){g.setColor(border);g.setStroke(new BasicStroke(thick));g.draw(new RoundRectangle2D.Float(thick/2f,thick/2f,getWidth()-thick-1,getHeight()-thick-1,radius*2,radius*2));}g.dispose();}}
    private static final class FoodArt extends JComponent{private static final Map<String,BufferedImage> IMAGES=new HashMap<>();private String name,category,path;private final boolean circle;FoodArt(String n,String c,int w,int h,int radius,boolean circle){this(n,c,w,h,radius,circle,null);}FoodArt(String n,String c,int w,int h,int radius,boolean circle,String path){name=n;category=c;this.path=path;this.circle=circle;setPreferredSize(new Dimension(w,h));setMinimumSize(new Dimension(w,h));setOpaque(false);}void setFood(String n,String c,String imagePath){name=n;category=c;path=imagePath;repaint();}private BufferedImage image(){if(path==null)return null;return IMAGES.computeIfAbsent(path,p->{try(InputStream in=FoodArt.class.getResourceAsStream(p)){return in==null?null:ImageIO.read(in);}catch(Exception ex){return null;}});}@Override protected void paintComponent(Graphics graphics){super.paintComponent(graphics);Graphics2D g=(Graphics2D)graphics.create();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);Shape shape=circle?new Ellipse2D.Float(0,0,getWidth(),getHeight()):new RoundRectangle2D.Float(0,0,getWidth(),getHeight(),18,18);g.clip(shape);BufferedImage image=image();if(image!=null){double scale=Math.max((double)getWidth()/image.getWidth(),(double)getHeight()/image.getHeight());int w=(int)(image.getWidth()*scale),h=(int)(image.getHeight()*scale);g.drawImage(image,(getWidth()-w)/2,(getHeight()-h)/2,w,h,null);}else{int seed=Objects.hash(name,category);Color a=Color.getHSBColor((seed&0xffff)/65535f,.30f,.96f),b=Color.getHSBColor(((seed>>>8)&0xffff)/65535f,.48f,.82f);g.setPaint(new GradientPaint(0,0,a,getWidth(),getHeight(),b));g.fill(shape);g.setColor(new Color(255,255,255,130));int m=Math.min(getWidth(),getHeight());g.fillOval(getWidth()/2-m/4,getHeight()/2-m/4,m/2,m/2);g.setColor(new Color(255,255,255,200));g.setStroke(new BasicStroke(Math.max(2,m*.025f)));g.drawOval(getWidth()/2-m/5,getHeight()/2-m/5,2*m/5,2*m/5);g.setColor(INK);g.setFont(getFont().deriveFont(Font.BOLD,Math.max(12,m*.20f)));String s=name==null||name.isBlank()?"Food":name.substring(0,1).toUpperCase(Locale.ROOT);FontMetrics fm=g.getFontMetrics();g.drawString(s,(getWidth()-fm.stringWidth(s))/2,getHeight()/2+fm.getAscent()/3);if(!circle&&getWidth()>140){g.setFont(getFont().deriveFont(Font.PLAIN,12f));g.drawString(category==null?"":category,14,getHeight()-12);}}g.dispose();}}
    private static final class FoodPlace{final String name,cuisine,branch,cover,eta;final double rating,deliveryFee;final List<FoodItem> items;FoodPlace(String n,String c,String b,String cover,double rating,String eta,double fee,List<FoodItem> i){name=n;cuisine=c;branch=b;this.cover=cover;this.rating=rating;this.eta=eta;deliveryFee=fee;items=List.copyOf(i);}}
    private static final class FoodItem{final String name,description,category,image;final double price;FoodItem(String n,String d,String c,double p,String image){name=n;description=d;category=c;price=p;this.image=image;}}
    private static final class CartLine{final FoodItem item;final String customization;final double unitPrice;int quantity;CartLine(FoodItem i,int q,String c,double p){item=i;quantity=q;customization=c;unitPrice=p;}double total(){return unitPrice*quantity;}}
    private static final class Demo {
        static List<FoodPlace> menu() {
            Map<String, List<FoodItem>> itemsByRestaurant = new LinkedHashMap<>();
            for (String name : List.of("Jollibee", "McDonald's", "Mang Inasal")) {
                itemsByRestaurant.put(name, new ArrayList<>());
            }
            try (InputStream stream = Demo.class.getResourceAsStream("/menu-catalog.tsv")) {
                if (stream == null) throw new IllegalStateException("Menu catalog resource is missing");
                try (Scanner rows = new Scanner(stream, StandardCharsets.UTF_8)) {
                    while (rows.hasNextLine()) {
                        String row = rows.nextLine();
                        if (row.isBlank()) continue;
                        String[] fields = row.split(String.valueOf((char) 9), -1);
                        if (fields.length != 6 || !itemsByRestaurant.containsKey(fields[0])) continue;
                        itemsByRestaurant.get(fields[0]).add(new FoodItem(fields[2], fields[3], fields[1],
                                Double.parseDouble(fields[4]), fields[5]));
                    }
                }
            } catch (java.io.IOException exception) {
                throw new IllegalStateException("Could not load restaurant menus", exception);
            }
            return List.of(
                    new FoodPlace("Jollibee", "Filipino Fast Food", "Jollibee Signal Village",
                            "/images/Banner/Jollibee Banner.jpg", 4.8, "20–30 min", 49,
                            itemsByRestaurant.get("Jollibee")),
                    new FoodPlace("McDonald's", "American Fast Food", "McDonald's Quezon City",
                            "/images/Banner/McDonalds Banner.jpg", 4.7, "15–25 min", 49,
                            itemsByRestaurant.get("McDonald's")),
                    new FoodPlace("Mang Inasal", "Filipino Inasal", "Mang Inasal Pasig City",
                            "/images/Banner/Mang Inasal Banner.jpg",
                            4.6, "25–35 min", 59, itemsByRestaurant.get("Mang Inasal")));
        }
    }

}
