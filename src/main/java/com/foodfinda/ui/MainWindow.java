package com.foodfinda.ui;

import com.foodfinda.map.MapSimulation;
import com.foodfinda.map.DemoMapLayout;
import com.foodfinda.map.DijkstraRouter;
import com.foodfinda.resources.Resources;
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
import java.io.File;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;
import java.util.prefs.BackingStoreException;

/** FoodFinda desktop ordering UI. All UI is constructed on the Swing EDT. */
public final class MainWindow {
    private static final Color YELLOW=new Color(246,185,59), LIGHT_YELLOW=new Color(255,243,213), CANVAS=new Color(244,245,247), MAIN=new Color(248,249,251), INK=new Color(32,35,33), MUTED=new Color(112,118,114), BORDER=new Color(232,234,232), GREEN=new Color(42,91,67);
    private static final int SEARCH_WIDTH=310, SEARCH_HEIGHT=38;
    private final JFrame frame=new JFrame("FoodFinda"); private final JPanel pages=new JPanel(new CardLayout()), sidebar=new JPanel(new BorderLayout(0,18)), nav=new JPanel();
    private final List<FoodPlace> restaurants=Demo.menu(); private final List<CartLine> cart=new ArrayList<>(); private final MapSimulation mapSimulation=new MapSimulation();
    private final Map<String,JButton> navButtons=new LinkedHashMap<>(); private String currentPage="Home",filterCategory="All",query="",restaurantQuery="",homeCategory="All";
    private FoodPlace selected=restaurants.get(0),cartRestaurant; private JLabel mapStatus; private JPanel menuRows,menuHero,menuPills,restaurantGrid,ordersPanel,checkoutSummary;
    private JLabel menuName,menuSubtitle; private SearchField homeSearch,restaurantSearch,menuSearch; private JPanel homeFeatured; private JScrollPane menuScroll,categoryScroll; private JButton cartButton;
    private JTextField customerName,customerPhone,deliveryAddress; private JTextArea deliveryNote; private JCheckBox urgent; private ButtonGroup paymentGroup; private String payment="Cash on delivery"; private List<JRadioButton> paymentRadioButtons=new ArrayList<>();
    private DeliveryMapPanel deliveryMapPanel; private boolean collapsed,ordersDirty=true;
    private Consumer<com.foodfinda.models.Restaurant> restaurantSelectionHandler = restaurant -> { };
    private String profileName="Alex Morgan",profileEmail="alex@example.com";
    private static final java.util.prefs.Preferences PREFS=java.util.prefs.Preferences.userNodeForPackage(MainWindow.class);
    private String savedAddress=""; private Location savedPin; private int savedHomeIndex=-1; private String savedPhone="09175550101";
    private JLabel settingsAddressLabel,settingsPinLabel;
    private JTextArea settingsAccountNameEmailLabel;
    private JComponent settingsAccountPicture;
    private BufferedImage profilePicture;

    public MainWindow(Object ignoredExistingApp){
        loadDeliveryPin();
        loadProfilePicture();
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);frame.setMinimumSize(new Dimension(1360,860));frame.setSize(1360,860);frame.setLocationRelativeTo(null);
        JPanel background=new JPanel(new BorderLayout());background.setBackground(CANVAS);JPanel shell=new JPanel(new BorderLayout(0,0));shell.setBackground(CANVAS);shell.setBorder(new EmptyBorder(0,0,0,0));sidebar.setBackground(Color.WHITE);sidebar.setPreferredSize(new Dimension(236,0));sidebar.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0,0,0,1,BORDER),new EmptyBorder(24,16,18,16)));shell.add(sidebar,BorderLayout.WEST);pages.setBackground(MAIN);
        pages.add(buildHome(),"Home");pages.add(buildDashboard(),"Map");pages.add(buildRestaurants(),"Restaurants");pages.add(buildMenu(),"Menu");pages.add(buildCheckout(),"Checkout");pages.add(buildOrders(),"Orders");pages.add(buildSettings(),"Settings");
        mapSimulation.addChangeListener(()->{ordersDirty=true;if(currentPage.equals("Orders"))refreshOrders();syncSavedPin();});shell.add(pages,BorderLayout.CENTER);background.add(shell,BorderLayout.CENTER);frame.setContentPane(background);rebuildSidebar();showPage("Home");
    }
    public void setRestaurantSelectionHandler(Consumer<com.foodfinda.models.Restaurant> handler){
        restaurantSelectionHandler = handler == null ? restaurant -> { } : handler;
    }
    public void show(){frame.setVisible(true);}

    private void rebuildSidebar(){
        sidebar.removeAll();
        sidebar.setPreferredSize(new Dimension(collapsed?78:236,0));
        JPanel brand=new JPanel(new BorderLayout(8,0));brand.setOpaque(false);
        JPanel identity=new JPanel(new GridBagLayout());identity.setOpaque(false);
        JLabel dashboardLabel=label("Dashboard",collapsed?15:17,true,INK);dashboardLabel.setFont(font(collapsed?15:17,true));dashboardLabel.setHorizontalAlignment(SwingConstants.CENTER);identity.add(dashboardLabel);
        brand.add(identity,BorderLayout.CENTER);
        JButton fold=UiStyles.ghost("",collapsed?"Open navigation":"Collapse navigation");
        java.net.URL toggleResource=Resources.url(collapsed?"/icons/open.png":"/icons/back.png");
        if(toggleResource!=null)fold.setIcon(new ImageIcon(new ImageIcon(toggleResource).getImage().getScaledInstance(18,18,Image.SCALE_SMOOTH)));
        fold.setPreferredSize(new Dimension(36,36));
        fold.setBorderPainted(false);fold.setContentAreaFilled(false);fold.setFocusPainted(false);fold.setRolloverEnabled(false);
        fold.addActionListener(e->{collapsed=!collapsed;rebuildSidebar();});brand.add(fold,BorderLayout.EAST);sidebar.add(brand,BorderLayout.NORTH);
        nav.setOpaque(false);nav.setBorder(new EmptyBorder(28,0,0,0));nav.setLayout(new BoxLayout(nav,BoxLayout.Y_AXIS));nav.removeAll();navButtons.clear();
        for(String name:List.of("Home","Restaurants","Orders","Map"))addNav(name);
        sidebar.add(nav,BorderLayout.CENTER);JPanel bottom=new JPanel(new BorderLayout());bottom.setOpaque(false);bottom.add(navButton("Settings"));sidebar.add(bottom,BorderLayout.SOUTH);sidebar.revalidate();sidebar.repaint();
    }
    private void addNav(String name){JButton b=navButton(name);nav.add(b);nav.add(Box.createVerticalStrut(6));navButtons.put(name,b);}
    private JButton navButton(String name){
        String target=name;
        String text=collapsed?"":name;
        boolean active=currentPage.equals(target)||(target.equals("Restaurants")&&currentPage.equals("Menu"));
        JButton b=new JButton(text){
            @Override protected void paintComponent(Graphics graphics){
                if(active){Graphics2D g=(Graphics2D)graphics.create();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.setColor(new Color(251,202,65));g.fill(new RoundRectangle2D.Float(0,0,getWidth(),getHeight(),16,16));g.dispose();}
                super.paintComponent(graphics);
            }
        };
        b.setOpaque(false);b.setContentAreaFilled(false);b.setHorizontalAlignment(SwingConstants.LEFT);b.setFont(font(14,true));b.setBorder(new EmptyBorder(12,14,12,8));b.setMaximumSize(new Dimension(Integer.MAX_VALUE,48));b.setToolTipText(collapsed?name:null);b.getAccessibleContext().setAccessibleName(name);b.putClientProperty(FlatClientProperties.BUTTON_TYPE,"roundRect");
        b.setIcon(navigationIcon(name,active?GREEN:INK));b.setIconTextGap(12);
        b.putClientProperty(FlatClientProperties.STYLE,"background: #FFFFFF; foreground: #202321; hoverForeground: #202321; pressedForeground: #202321");
        b.addActionListener(e->showPage(target));return b;
    }
    private void showPage(String page){currentPage=page;((CardLayout)pages.getLayout()).show(pages,page);rebuildSidebar();if(page.equals("Orders")&&ordersDirty)refreshOrders();if(page.equals("Checkout"))refreshCheckout();}
    private static Icon navigationIcon(String name,Color fallbackColor){
        String file=switch(name){case "Home"->"home.png";case "Restaurants"->"restaurant.png";case "Orders"->"order.png";case "Map"->"map.png";case "Settings"->"settings.png";default->null;};
        if(file==null)return new NavigationIcon(name,fallbackColor);
        ImageIcon icon=Resources.icon("/icons/"+file,14,14);
        return icon==null?new NavigationIcon(name,fallbackColor):icon;
    }
    private JPanel page(String title,boolean search){
        final String pageTitle = title == null ? "" : title;
        JPanel root=new JPanel(new BorderLayout(0,22));root.setBackground(MAIN);root.setBorder(new EmptyBorder(25,30,26,30));
        JPanel header=new JPanel(new BorderLayout(18,0));header.setOpaque(false);JPanel heading=vertical();heading.add(label(pageTitle,27,true,INK));
        String subtitle=switch(pageTitle){case "Home"->"Find something delicious for today.";case "Restaurants"->"Browse local favorites and their menus.";case "Orders"->"Your recent orders and delivery updates.";case "Map"->"Follow the rider on the delivery grid.";case "Checkout"->"Review your order before placing it.";case "Restaurant"->"Explore the menu and customize your order.";default->"Your FoodFinda account and preferences.";};
        heading.add(label(subtitle,13,false,MUTED));header.add(heading,BorderLayout.WEST);
        if(search){SearchField f=new SearchField("Search "+pageTitle.toLowerCase(Locale.ROOT));f.setPreferredSize(new Dimension(SEARCH_WIDTH,SEARCH_HEIGHT));JPanel searchSlot=new JPanel(new FlowLayout(FlowLayout.RIGHT,0,8));searchSlot.setOpaque(false);searchSlot.add(f);header.add(searchSlot,BorderLayout.EAST);if(pageTitle.equals("Home"))homeSearch=f;if(pageTitle.equals("Restaurants"))restaurantSearch=f;}
        root.add(header,BorderLayout.NORTH);return root;
    }
    private JPanel buildHome(){
        JPanel page=page("Home",true);
        JPanel body=vertical();
        RoundedPanel hero=card(new Color(255,244,218),20);
        hero.setLayout(new BorderLayout(30,0));hero.setBorder(new EmptyBorder(16,24,16,24));
        JPanel copy=vertical();
        RoundedPanel eyebrow=card(new Color(255,235,184),13);eyebrow.setLayout(new BorderLayout());eyebrow.setBorder(new EmptyBorder(5,10,5,10));
        JLabel eyebrowText=label("A LITTLE JOY, DELIVERED",10,true,INK);eyebrow.add(eyebrowText,BorderLayout.CENTER);eyebrow.setAlignmentX(Component.LEFT_ALIGNMENT);eyebrow.setPreferredSize(new Dimension(154,26));eyebrow.setMinimumSize(new Dimension(154,26));eyebrow.setMaximumSize(new Dimension(154,26));copy.add(eyebrow);
        copy.add(Box.createVerticalStrut(5));
        JLabel headline=label("<html>Good food,<br>good mood.</html>",30,true,INK);headline.setAlignmentX(Component.LEFT_ALIGNMENT);copy.add(headline);
        copy.add(Box.createVerticalStrut(4));
        JLabel description=label("Find the dishes you love from local favorites.",14,false,MUTED);description.setAlignmentX(Component.LEFT_ALIGNMENT);copy.add(description);
        copy.add(Box.createVerticalStrut(9));
        JButton explore=UiStyles.primary("Explore restaurants");explore.setPreferredSize(new Dimension(190,42));explore.setMinimumSize(new Dimension(190,42));explore.setMaximumSize(new Dimension(190,42));explore.setAlignmentX(Component.LEFT_ALIGNMENT);explore.putClientProperty(FlatClientProperties.STYLE,"background: #F6B93B; foreground: #202321; hoverBackground: #FBCB4B; hoverForeground: #202321; pressedBackground: #E7A82B; pressedForeground: #202321");explore.addActionListener(e->{homeCategory="All";showPage("Restaurants");});copy.add(explore);
        hero.add(copy,BorderLayout.CENTER);
        FoodArt heroImage=new FoodArt("Jollibee","Favorites",310,210,16,false,restaurants.get(0).cover);heroImage.setImageBackground(Color.WHITE);hero.add(heroImage,BorderLayout.EAST);
        hero.setPreferredSize(new Dimension(900,242));body.add(hero);body.add(Box.createVerticalStrut(27));
        JPanel categoryHeading=new JPanel(new BorderLayout());categoryHeading.setOpaque(false);
        categoryHeading.add(label("Browse by category",20,true,INK),BorderLayout.WEST);
        categoryHeading.add(label("Quick picks",12,true,MUTED),BorderLayout.EAST);body.add(categoryHeading);body.add(Box.createVerticalStrut(12));
        JPanel cats=new JPanel(new GridLayout(0,3,14,12));cats.setOpaque(false);
        for(String category:categories().stream().limit(6).toList()){
            RoundedPanel tile=card(Color.WHITE,15);tile.setLayout(new BorderLayout(11,0));tile.setBorder(new EmptyBorder(9,11,9,11));
            tile.add(new FoodArt(category,"",66,58,12,false,categoryImage(category)),BorderLayout.WEST);tile.add(label(category,14,true,INK),BorderLayout.CENTER);
            tile.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));tile.addMouseListener(click(e->{FoodPlace target=selected.items.stream().anyMatch(item->item.category.equalsIgnoreCase(category))?selected:restaurants.stream().filter(place->place.items.stream().anyMatch(item->item.category.equalsIgnoreCase(category))).findFirst().orElse(null);if(target!=null)selectRestaurant(target,category);}));cats.add(tile);
        }
        cats.setPreferredSize(new Dimension(900,145));body.add(cats);body.add(Box.createVerticalStrut(27));
        JPanel restaurantsHeading=new JPanel(new BorderLayout());restaurantsHeading.setOpaque(false);
        restaurantsHeading.add(label("Popular restaurants",20,true,INK),BorderLayout.WEST);
        restaurantsHeading.add(label("See what's cooking nearby",12,false,MUTED),BorderLayout.EAST);body.add(restaurantsHeading);body.add(Box.createVerticalStrut(12));
        homeFeatured=new JPanel(new GridLayout(1,2,16,0));homeFeatured.setOpaque(false);homeFeatured.setPreferredSize(new Dimension(900,340));homeFeatured.setMaximumSize(new Dimension(Integer.MAX_VALUE,340));body.add(homeFeatured);
        page.add(scroll(body),BorderLayout.CENTER);
        homeSearch.addDocumentListener(doc(this::refreshHomeSearch));
        homeSearch.addActionListener(e->{restaurantQuery=homeSearch.getText().trim();homeCategory="All";restaurantSearch.setText(restaurantQuery);showPage("Restaurants");refreshRestaurants();});
        refreshHomeSearch();return page;
    }
    private void refreshHomeSearch(){if(homeFeatured==null)return;homeFeatured.removeAll();String q=homeSearch.getText().trim().toLowerCase(Locale.ROOT);List<FoodPlace> found=restaurants.stream().filter(r->q.isBlank()||(r.name+" "+r.cuisine+" "+r.branch).toLowerCase(Locale.ROOT).contains(q)).limit(2).toList();if(found.isEmpty())homeFeatured.add(emptyState("No restaurants match your search","Clear search",()->homeSearch.setText("")));else found.forEach(r->homeFeatured.add(restaurantCard(r)));homeFeatured.revalidate();homeFeatured.repaint();}
    private JPanel buildDashboard(){JPanel p=page("Map",false);JPanel content=new JPanel(new BorderLayout(0,16));content.setOpaque(false);RoundedPanel mapCard=card(Color.WHITE,14);mapCard.setLayout(new BorderLayout(0,12));mapCard.setBorder(new EmptyBorder(18,20,18,20));JPanel header=new JPanel(new BorderLayout(12,0));header.setOpaque(false);JPanel heading=vertical();heading.add(label("Delivery map",20,true,INK));heading.add(label("Live grid delivery simulation",13,false,MUTED));header.add(heading,BorderLayout.WEST);RoundedPanel status=card(LIGHT_YELLOW,16);status.setBorder(new EmptyBorder(7,12,7,12));mapStatus=label("Paused | Tick 0",12,true,INK);status.add(mapStatus);header.add(status,BorderLayout.EAST);mapCard.add(header,BorderLayout.NORTH);deliveryMapPanel=new DeliveryMapPanel(mapSimulation);deliveryMapPanel.addStateListener(()->mapStatus.setText((deliveryMapPanel.isRunning()?"Running":"Paused")+" | Tick "+deliveryMapPanel.tickCount()));mapCard.add(deliveryMapPanel,BorderLayout.CENTER);content.add(mapCard);p.add(content,BorderLayout.CENTER);return p;}
    private JPanel buildRestaurants(){JPanel p=page("Restaurants",true);restaurantGrid=new ResponsivePanel(new GridLayout(0,2,18,18));restaurantGrid.setOpaque(false);JPanel content=new JPanel(new BorderLayout());content.setOpaque(false);content.setBorder(new EmptyBorder(12,0,0,0));content.add(scroll(restaurantGrid),BorderLayout.CENTER);p.add(content,BorderLayout.CENTER);restaurantSearch.addDocumentListener(doc(()->{restaurantQuery=restaurantSearch.getText().trim();homeCategory="All";refreshRestaurants();}));refreshRestaurants();return p;}
    private List<String> categories(){return restaurants.stream().flatMap(r->r.items.stream()).map(i->i.category).distinct().sorted(String.CASE_INSENSITIVE_ORDER).toList();}
    private String categoryImage(String category){return restaurants.stream().flatMap(place->place.items.stream()).filter(item->item.category.equalsIgnoreCase(category)).map(item->item.image).filter(path->path!=null&&!path.isBlank()).findFirst().orElse(null);}
    private void refreshRestaurants(){if(restaurantGrid==null)return;restaurantGrid.removeAll();String q=restaurantQuery.toLowerCase(Locale.ROOT);List<FoodPlace> matches=restaurants.stream().filter(r->(homeCategory.equals("All")||r.items.stream().anyMatch(i->i.category.equalsIgnoreCase(homeCategory)))&&(q.isBlank()||(r.name+" "+r.cuisine+" "+r.branch).toLowerCase(Locale.ROOT).contains(q))).toList();if(matches.isEmpty()){JPanel empty=emptyState("No restaurants match your search","Clear search",()->{restaurantQuery="";homeCategory="All";if(restaurantSearch!=null)restaurantSearch.setText("");if(homeSearch!=null)homeSearch.setText("");refreshRestaurants();});restaurantGrid.setLayout(new BorderLayout());restaurantGrid.add(empty); }else{restaurantGrid.setLayout(new GridLayout(0,2,18,18));matches.forEach(r->restaurantGrid.add(restaurantCard(r)));}restaurantGrid.revalidate();restaurantGrid.repaint();}
    private JPanel restaurantCard(FoodPlace place){
        RoundedPanel card=card(Color.WHITE,17);card.setLayout(new BorderLayout(0,0));card.setBorder(new EmptyBorder(10,10,12,10));
        BannerComposition banner=new BannerComposition(place);card.add(banner,BorderLayout.NORTH);
        JPanel details=vertical();details.setBorder(new EmptyBorder(0,10,0,10));
        details.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel name=label(place.name,18,true,INK);name.setAlignmentX(Component.LEFT_ALIGNMENT);details.add(name);
        JLabel cuisine=label(place.cuisine,12,true,MUTED);cuisine.setAlignmentX(Component.LEFT_ALIGNMENT);details.add(cuisine);
        JPanel facts=new JPanel(new FlowLayout(FlowLayout.LEFT,13,12));facts.setOpaque(false);facts.setBorder(new EmptyBorder(0,-4,0,0));
        facts.add(metadataItem("star",String.valueOf(place.rating)));
        facts.add(metadataItem("clock",place.eta.replace(" min"," mins")));
        facts.add(metadataItem("pin",place.branch));facts.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(details,BorderLayout.CENTER);card.add(facts,BorderLayout.SOUTH);card.setPreferredSize(new Dimension(420,340));card.setMaximumSize(new Dimension(Integer.MAX_VALUE,340));
        MouseAdapter openMenu=new MouseAdapter(){@Override public void mouseClicked(MouseEvent e){selectRestaurant(place);}};
        addClickListenerRecursively(card,openMenu);
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return card;
    }
    private JLabel metadataItem(String icon,String text){JLabel item=label(text,11,true,MUTED);item.setIcon(new MetadataIcon(icon));item.setIconTextGap(5);return item;}
    private void addClickListenerRecursively(Component component,MouseListener listener){component.addMouseListener(listener);if(component instanceof Container container)for(Component child:container.getComponents())addClickListenerRecursively(child,listener);}
    private void selectRestaurant(FoodPlace place){selectRestaurant(place,"All");}
    private void selectRestaurant(FoodPlace place,String category){selected=place;filterCategory=category;query="";if(menuSearch!=null)menuSearch.setText("");refreshMenuHeader();refreshMenu();showPage("Menu");if(menuScroll!=null)SwingUtilities.invokeLater(()->menuScroll.getVerticalScrollBar().setValue(0));int index=mapSimulation.restaurantNames().indexOf(place.name);if(index>=0)restaurantSelectionHandler.accept(new com.foodfinda.models.Restaurant(index+1,place.name,place.cuisine,place.branch,true,place.rating,mapSimulation.restaurants().get(index).location()));}

    private JPanel buildMenu(){JPanel p=page("Restaurant",false);JPanel body=vertical();JLabel backLink=label("Restaurants",13,true,MUTED);backLink.setIcon(Resources.icon("/icons/back.png",16,16));backLink.setIconTextGap(6);backLink.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));backLink.setToolTipText("Back to restaurants");backLink.getAccessibleContext().setAccessibleName("Back to restaurants");backLink.addMouseListener(new MouseAdapter(){@Override public void mouseClicked(MouseEvent e){showPage("Restaurants");}@Override public void mouseEntered(MouseEvent e){backLink.setForeground(new Color(82,88,85));}@Override public void mouseExited(MouseEvent e){backLink.setForeground(MUTED);}});JPanel toolbar=new JPanel(new BorderLayout(16,0));toolbar.setOpaque(false);toolbar.add(backLink,BorderLayout.WEST);JPanel controls=new JPanel(new FlowLayout(FlowLayout.RIGHT,12,0));controls.setOpaque(false);cartButton=UiStyles.ghost("0","Open cart");cartButton.setIcon(resourceIcon("cart.png",24,24));cartButton.setIconTextGap(5);cartButton.setBorderPainted(false);cartButton.setContentAreaFilled(false);cartButton.setFocusPainted(false);cartButton.setFocusable(false);cartButton.setRolloverEnabled(false);cartButton.setOpaque(false);cartButton.setPreferredSize(new Dimension(88,38));cartButton.getAccessibleContext().setAccessibleName("Cart");cartButton.addActionListener(e->showCart());controls.add(cartButton);menuSearch=new SearchField("Search");menuSearch.setPreferredSize(new Dimension(SEARCH_WIDTH,SEARCH_HEIGHT));menuSearch.addDocumentListener(doc(()->{query=menuSearch.getText().trim();refreshMenu();}));controls.add(menuSearch);toolbar.add(controls,BorderLayout.EAST);toolbar.addComponentListener(new ComponentAdapter(){@Override public void componentResized(ComponentEvent e){int available=toolbar.getWidth()-backLink.getPreferredSize().width-cartButton.getPreferredSize().width-72;int searchWidth=Math.min(SEARCH_WIDTH,Math.max(150,available));menuSearch.setPreferredSize(new Dimension(searchWidth,SEARCH_HEIGHT));controls.revalidate();}});toolbar.setMaximumSize(new Dimension(Integer.MAX_VALUE,toolbar.getPreferredSize().height));body.add(toolbar);body.add(Box.createRigidArea(new Dimension(0,18)));menuHero=card(Color.WHITE,12);menuHero.setLayout(new BorderLayout(0,12));menuHero.setBorder(new EmptyBorder(14,14,14,14));JPanel identity=new JPanel(new BorderLayout(24,0));identity.setOpaque(false);BrandBadge heroLogo=new BrandBadge(selected.name);heroLogo.setPreferredSize(new Dimension(72,72));identity.add(heroLogo,BorderLayout.WEST);JPanel head=vertical();menuName=label("",22,true,INK);menuName.setAlignmentX(Component.LEFT_ALIGNMENT);menuSubtitle=label("",11,false,MUTED);menuSubtitle.setAlignmentX(Component.LEFT_ALIGNMENT);head.add(menuName);head.add(Box.createVerticalStrut(8));head.add(menuSubtitle);identity.add(head,BorderLayout.CENTER);menuHero.add(identity,BorderLayout.NORTH);menuPills=new JPanel();menuPills.setLayout(new BoxLayout(menuPills,BoxLayout.X_AXIS));menuPills.setOpaque(false);categoryScroll=new JScrollPane(menuPills,ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER,ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);categoryScroll.setBorder(null);categoryScroll.setOpaque(false);categoryScroll.setPreferredSize(new Dimension(400,48));categoryScroll.getViewport().setOpaque(false);categoryScroll.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);MouseWheelListener categoryWheel=e->{JScrollBar bar=categoryScroll.getHorizontalScrollBar();int direction=e.getWheelRotation();if((e.getModifiersEx()&InputEvent.SHIFT_DOWN_MASK)!=0&&e.getPreciseWheelRotation()!=0)direction=(int)Math.signum(e.getPreciseWheelRotation());bar.setValue(bar.getValue()+direction*48);e.consume();};categoryScroll.addMouseWheelListener(categoryWheel);menuPills.addMouseWheelListener(categoryWheel);menuHero.add(categoryScroll,BorderLayout.CENTER);body.add(menuHero);body.add(Box.createRigidArea(new Dimension(0,14)));menuRows=vertical();body.add(menuRows);menuScroll=new JScrollPane(body,ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS,ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);menuScroll.setBorder(null);menuScroll.getViewport().setBackground(MAIN);menuScroll.getVerticalScrollBar().setUnitIncrement(18);menuScroll.getVerticalScrollBar().setBackground(new Color(248,249,251));menuScroll.getVerticalScrollBar().putClientProperty(FlatClientProperties.STYLE,"track: #F8F9FB");JScrollBar menuVerticalBar=menuScroll.getVerticalScrollBar();menuVerticalBar.getModel().addChangeListener(e->menuVerticalBar.setVisible(menuVerticalBar.getModel().getMaximum()>menuVerticalBar.getModel().getExtent()));menuScroll.putClientProperty("JScrollPane.smoothScrolling",true);p.add(menuScroll,BorderLayout.CENTER);refreshMenuHeader();refreshMenu();return p;}
    private String restaurantTagline(FoodPlace place){return switch(place.name){case "Jollibee"->"Bida ang Saya! Crispylicious Chickenjoy & sweet-style favorites.";case "McDonald's"->"I'm lovin' it. Burgers, fries, and McDo favorites.";case "Mang Inasal"->"Ihaw-Sarap grilled chicken, inasal, and Filipino favorites.";default->place.cuisine+" favorites from "+place.branch;};}
    private JButton backNavigationButton(String text,Runnable action){JButton button=new JButton(text,Resources.icon("/icons/back.png",16,16));button.setFont(font(13,true));button.setForeground(MUTED);button.setIconTextGap(6);button.setHorizontalAlignment(SwingConstants.LEFT);button.setVerticalAlignment(SwingConstants.CENTER);button.setMargin(new Insets(0,0,0,0));button.setBorder(BorderFactory.createEmptyBorder());button.setContentAreaFilled(false);button.setOpaque(false);button.setBorderPainted(false);button.setFocusPainted(false);button.setRolloverEnabled(false);button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));button.setToolTipText(text);button.getAccessibleContext().setAccessibleName(text);button.addMouseListener(new MouseAdapter(){@Override public void mouseEntered(MouseEvent e){button.setForeground(new Color(82,88,85));}@Override public void mouseExited(MouseEvent e){button.setForeground(MUTED);}});button.addActionListener(e->action.run());return button;}
    private void refreshMenuHeader(){if(menuName==null)return;menuName.setText(selected.name);menuSubtitle.setText(restaurantTagline(selected));JPanel identity=(JPanel)menuHero.getComponent(0);((BrandBadge)identity.getComponent(0)).setRestaurant(selected.name);menuPills.removeAll();List<String> cats=new ArrayList<>();cats.add("All");selected.items.stream().map(i->i.category).distinct().sorted(String.CASE_INSENSITIVE_ORDER).forEach(cats::add);if(!cats.contains(filterCategory))filterCategory="All";int contentWidth=0;for(String c:cats){JButton b=UiStyles.pill(c,c.equals(filterCategory));b.putClientProperty(FlatClientProperties.STYLE,"background: "+(c.equals(filterCategory)?"#FBCB3D":"#EFEFEF")+"; foreground: #202321; hoverBackground: "+(c.equals(filterCategory)?"#FBCB3D":"#EFEFEF")+"; hoverForeground: #202321; pressedBackground: "+(c.equals(filterCategory)?"#FBCB3D":"#EFEFEF")+"; pressedForeground: #202321");b.setFocusPainted(false);b.setFocusable(false);int pillWidth=Math.max(112,b.getFontMetrics(b.getFont()).stringWidth(c)+38);b.setPreferredSize(new Dimension(pillWidth,38));b.setMinimumSize(new Dimension(pillWidth,38));b.setMaximumSize(new Dimension(pillWidth,38));menuPills.add(b);menuPills.add(Box.createHorizontalStrut(14));contentWidth+=pillWidth+14;b.addMouseWheelListener(e->{JScrollBar bar=categoryScroll.getHorizontalScrollBar();bar.setValue(bar.getValue()+e.getWheelRotation()*48);e.consume();});b.addActionListener(e->{filterCategory=c;refreshMenuHeader();refreshMenu();});}menuPills.setPreferredSize(new Dimension(contentWidth,42));menuPills.setMinimumSize(new Dimension(contentWidth,42));menuPills.setMaximumSize(new Dimension(contentWidth,42));menuPills.revalidate();categoryScroll.getViewport().setViewSize(new Dimension(contentWidth,42));categoryScroll.revalidate();menuHero.revalidate();Dimension headerSize=menuHero.getPreferredSize();menuHero.setMaximumSize(new Dimension(Integer.MAX_VALUE,headerSize.height));menuPills.repaint();}
    private void refreshMenu(){if(menuRows==null)return;menuRows.removeAll();List<FoodItem> items=selected.items.stream().filter(i->filterCategory.equals("All")||i.category.equalsIgnoreCase(filterCategory)).filter(i->query.isBlank()||i.name.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))).toList();if(items.isEmpty())menuRows.add(emptyState("No items match your filter","Reset filters",()->{filterCategory="All";query="";if(menuSearch!=null)menuSearch.setText("");refreshMenuHeader();refreshMenu();}));else for(FoodItem item:items){JPanel row=menuRow(item);row.addMouseListener(click(e->showItemDialog(item)));menuRows.add(row);menuRows.add(Box.createVerticalStrut(9));}updateCartCount();menuRows.revalidate();menuRows.repaint();}
    private int cartQuantity(){return cart.stream().mapToInt(line->line.quantity).sum();}
    private void updateCartCount(){
        if(cartButton==null)return;
        int quantity=cartQuantity();String count=Integer.toString(quantity);cartButton.setText(count);cartButton.setIconTextGap(5);
        Insets insets=cartButton.getInsets();
        int width=Math.max(88,24+5+cartButton.getFontMetrics(cartButton.getFont()).stringWidth(count)+insets.left+insets.right+18);
        Dimension size=new Dimension(width,38);cartButton.setPreferredSize(size);cartButton.setMinimumSize(size);cartButton.setMaximumSize(size);
        cartButton.setToolTipText(quantity==0?"Cart is empty":quantity+" items in cart");cartButton.getAccessibleContext().setAccessibleName(quantity==0?"Cart, empty":"Cart, "+quantity+" items");
        cartButton.revalidate();
    }
    private JPanel menuRow(FoodItem item){
        RoundedPanel row=card(Color.WHITE,14);row.setLayout(new BorderLayout(20,0));row.setBorder(new EmptyBorder(18,22,18,20));
        FoodArt thumbnail=new FoodArt(selected.name,item.category,76,64,11,false,item.image);thumbnail.setImageBackground(Color.WHITE);row.add(thumbnail,BorderLayout.WEST);
        JPanel info=vertical();info.add(label(item.name,14,true,INK));info.add(label(item.description,12,false,MUTED));
        info.add(Box.createVerticalStrut(5));info.add(label(money(item.price),13,true,INK));row.add(info,BorderLayout.CENTER);
        JButton add=new JButton("+"){
            @Override protected void paintComponent(Graphics graphics){Graphics2D g=(Graphics2D)graphics.create();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);ButtonModel buttonModel=getModel();Color fill=buttonModel.isPressed()?new Color(224,164,42):buttonModel.isRollover()?new Color(255,202,73):YELLOW;int diameter=Math.min(getWidth(),getHeight())-2;int x=(getWidth()-diameter)/2,y=(getHeight()-diameter)/2+16;g.setColor(fill);g.fillOval(x,y,diameter,diameter);if(isFocusOwner()){g.setColor(new Color(42,91,67));g.setStroke(new BasicStroke(1.5f));g.drawOval(x,y,diameter-1,diameter-1);}g.setColor(Color.WHITE);g.setFont(font(22,true));FontMetrics metrics=g.getFontMetrics();g.drawString("+",(getWidth()-metrics.stringWidth("+"))/2,(getHeight()-metrics.getHeight())/2+metrics.getAscent()+16);g.dispose();}
        };add.setFont(font(22,true));add.setForeground(Color.WHITE);add.setBackground(YELLOW);add.setOpaque(false);add.setBorderPainted(false);add.setFocusPainted(false);add.setContentAreaFilled(false);add.setPreferredSize(new Dimension(36,36));add.setMinimumSize(new Dimension(36,36));add.setMaximumSize(new Dimension(36,36));add.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));add.setRolloverEnabled(true);add.setToolTipText("Customize and add to cart");add.addActionListener(e->showItemDialog(item));row.add(add,BorderLayout.EAST);row.setMaximumSize(new Dimension(Integer.MAX_VALUE,122));
        return row;
    }
    private JPanel buildCheckout(){
        JPanel p=page("Checkout",false);
        CheckoutColumns columns=new CheckoutColumns();columns.setLayout(new GridLayout(1,2,18,0));columns.setOpaque(false);
        JPanel left=vertical();left.setAlignmentX(Component.LEFT_ALIGNMENT);
        RoundedPanel details=card(Color.WHITE,14);details.setLayout(new BoxLayout(details,BoxLayout.Y_AXIS));details.setBorder(new EmptyBorder(18,18,18,18));details.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel customerHeading=label("Customer details",18,true,INK);customerHeading.setAlignmentX(Component.LEFT_ALIGNMENT);details.add(customerHeading);details.add(Box.createVerticalStrut(14));
        customerName=new JTextField(profileName);customerPhone=new JTextField(savedPhone);deliveryAddress=new JTextField(savedAddress==null?"":savedAddress);deliveryAddress.setEditable(false);deliveryAddress.setToolTipText("Your saved delivery address. Use Change to update the map pin.");deliveryNote=new JTextArea(3,20);deliveryNote.setLineWrap(true);deliveryNote.setWrapStyleWord(true);deliveryNote.setFont(font(14,false));
        JPanel detailContent=vertical();detailContent.setAlignmentX(Component.LEFT_ALIGNMENT);addField(detailContent,"Full name",customerName,"Enter your full name");addField(detailContent,"Phone number",customerPhone,"Enter your phone number");addAddressField(detailContent);addField(detailContent,"Additional note",deliveryNote,"Optional delivery instructions");
        urgent=new JCheckBox("Urgent delivery");urgent.setFont(font(14,false));urgent.setOpaque(false);urgent.setToolTipText("Request priority dispatch");JPanel urgentRow=new JPanel(new BorderLayout());urgentRow.setOpaque(true);urgentRow.setBackground(new Color(250,251,252));urgentRow.setBorder(new EmptyBorder(8,10,8,10));urgentRow.setAlignmentX(Component.LEFT_ALIGNMENT);urgentRow.setMaximumSize(new Dimension(Integer.MAX_VALUE,42));urgentRow.add(urgent);detailContent.add(urgentRow);
        details.add(detailContent);details.setMaximumSize(new Dimension(Integer.MAX_VALUE,Integer.MAX_VALUE));left.add(details);left.add(Box.createVerticalStrut(14));
        RoundedPanel pay=card(Color.WHITE,14);pay.setLayout(new BoxLayout(pay,BoxLayout.Y_AXIS));pay.setBorder(new EmptyBorder(18,18,18,18));pay.setAlignmentX(Component.LEFT_ALIGNMENT);JLabel paymentHeading=label("Payment method",18,true,INK);JPanel paymentHeader=new JPanel(new BorderLayout());paymentHeader.setOpaque(false);paymentHeader.setAlignmentX(Component.LEFT_ALIGNMENT);paymentHeader.setMaximumSize(new Dimension(Integer.MAX_VALUE,paymentHeading.getPreferredSize().height));paymentHeader.add(paymentHeading,BorderLayout.WEST);pay.add(paymentHeader);pay.add(Box.createVerticalStrut(12));
        paymentGroup=new ButtonGroup();List<Runnable> updatePaymentOptions=new ArrayList<>();for(String method:List.of("Cash on delivery","GCash","PayMaya")){JRadioButton rb=new JRadioButton();paymentRadioButtons.add(rb);rb.setFont(font(14,false));rb.setOpaque(false);rb.setFocusPainted(false);rb.setSelected(method.equals(payment)||method.equals("PayMaya")&&payment.startsWith("Maya"));rb.getAccessibleContext().setAccessibleName(method);rb.setToolTipText("Choose payment display method");paymentGroup.add(rb);JPanel option=new JPanel(new BorderLayout(8,0));option.setOpaque(true);option.setPreferredSize(new Dimension(0,48));option.setMinimumSize(new Dimension(0,48));option.setMaximumSize(new Dimension(Integer.MAX_VALUE,48));JPanel selection=new JPanel(new GridBagLayout());selection.setOpaque(false);selection.setAlignmentX(Component.LEFT_ALIGNMENT);GridBagConstraints cell=new GridBagConstraints();cell.gridy=0;cell.anchor=GridBagConstraints.CENTER;cell.insets=new Insets(0,0,0,8);cell.gridx=0;selection.add(paymentRadioSlot(rb),cell);
            Icon logo=paymentMethodIcon(method,paymentIconSize(method),paymentIconSize(method));if(logo!=null){cell.gridx=1;selection.add(paymentIconSlot(logo),cell);}
            JLabel name=label(method,14,false,INK);cell.gridx=2;cell.weightx=1;cell.fill=GridBagConstraints.HORIZONTAL;cell.insets=new Insets(0,0,0,0);selection.add(name,cell);option.add(selection,BorderLayout.CENTER);
            Runnable updateOption=()->{boolean selected=rb.isSelected();option.setBackground(selected?new Color(255,248,225):Color.WHITE);option.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(selected?YELLOW:BORDER,1,true),new EmptyBorder(8,11,8,11)));};updatePaymentOptions.add(updateOption);option.addMouseListener(new MouseAdapter(){@Override public void mouseClicked(MouseEvent e){rb.doClick();}@Override public void mouseEntered(MouseEvent e){if(!rb.isSelected())option.setBackground(new Color(250,251,252));}@Override public void mouseExited(MouseEvent e){updateOption.run();}});rb.addActionListener(e->{updatePaymentOptions.forEach(Runnable::run);payment=method;refreshCheckout();});updateOption.run();pay.add(option);pay.add(Box.createVerticalStrut(7));}
        left.add(pay);
        pay.setMinimumSize(new Dimension(0,pay.getPreferredSize().height));pay.setMaximumSize(new Dimension(Integer.MAX_VALUE,pay.getPreferredSize().height));details.setMinimumSize(new Dimension(0,details.getPreferredSize().height));
        checkoutSummary=vertical();checkoutSummary.setAlignmentX(Component.LEFT_ALIGNMENT);RoundedPanel summary=card(Color.WHITE,14);summary.setLayout(new BorderLayout());summary.setBorder(new EmptyBorder(18,18,18,18));summary.add(checkoutSummary,BorderLayout.CENTER);columns.add(left);columns.add(summary);
        columns.addComponentListener(new ComponentAdapter(){private boolean narrow;@Override public void componentResized(ComponentEvent e){boolean next=columns.getWidth()<820;if(narrow!=next){narrow=next;columns.setLayout(new GridLayout(narrow?2:1,narrow?1:2,0,narrow?14:0));columns.revalidate();}}});
        p.add(scroll(columns),BorderLayout.CENTER);DocumentListener live=doc(this::refreshCheckout);customerName.getDocument().addDocumentListener(live);customerPhone.getDocument().addDocumentListener(live);urgent.addActionListener(e->refreshCheckout());refreshCheckout();return p;
    }
    private void addField(JPanel panel,String name,JComponent field,String placeholder){
        JPanel group=new JPanel();group.setOpaque(false);group.setLayout(new BoxLayout(group,BoxLayout.Y_AXIS));JLabel caption=label(name,13,true,INK);caption.setAlignmentX(Component.LEFT_ALIGNMENT);group.add(caption);group.add(Box.createVerticalStrut(6));
        field.setFont(font(14,false));field.setBackground(Color.WHITE);field.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER,1,true),new EmptyBorder(8,10,8,10)));field.setPreferredSize(new Dimension(220,40));field.setMinimumSize(new Dimension(0,40));field.setMaximumSize(new Dimension(Integer.MAX_VALUE,40));field.setAlignmentX(Component.LEFT_ALIGNMENT);field.getAccessibleContext().setAccessibleName(name);field.setToolTipText(placeholder);boolean expandable=false;if(field instanceof JTextField text)text.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT,placeholder);if(field instanceof JTextArea area){expandable=true;area.setLineWrap(true);area.setWrapStyleWord(true);area.setBorder(new EmptyBorder(8,10,8,10));JScrollPane noteScroll=new JScrollPane(area);noteScroll.setBorder(BorderFactory.createLineBorder(BORDER,1,true));noteScroll.setPreferredSize(new Dimension(220,82));noteScroll.setMinimumSize(new Dimension(0,82));noteScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE,Integer.MAX_VALUE));group.add(noteScroll);}else group.add(field);panel.add(group);if(!expandable)group.setMaximumSize(new Dimension(Integer.MAX_VALUE,group.getPreferredSize().height));panel.add(Box.createVerticalStrut(12));
    }
    private void addAddressField(JPanel panel){
        JPanel group=new JPanel();group.setOpaque(false);group.setLayout(new BoxLayout(group,BoxLayout.Y_AXIS));JLabel caption=label("Delivery address",13,true,INK);caption.setAlignmentX(Component.LEFT_ALIGNMENT);group.add(caption);group.add(Box.createVerticalStrut(6));
        deliveryAddress.setFont(font(14,false));deliveryAddress.setBackground(Color.WHITE);deliveryAddress.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER,1,true),new EmptyBorder(8,10,8,10)));deliveryAddress.setPreferredSize(new Dimension(220,40));deliveryAddress.setMinimumSize(new Dimension(0,40));deliveryAddress.setMaximumSize(new Dimension(Integer.MAX_VALUE,40));deliveryAddress.setAlignmentX(Component.LEFT_ALIGNMENT);deliveryAddress.getAccessibleContext().setAccessibleName("Delivery address");deliveryAddress.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT,"Set your delivery address and map pin");
        JPanel row=new JPanel(new BorderLayout(8,0));row.setOpaque(false);row.setAlignmentX(Component.LEFT_ALIGNMENT);row.setMaximumSize(new Dimension(Integer.MAX_VALUE,40));row.add(deliveryAddress,BorderLayout.CENTER);
        JButton change=UiStyles.secondary("Change");change.setPreferredSize(new Dimension(88,40));change.setMinimumSize(new Dimension(88,40));change.setMaximumSize(new Dimension(88,40));change.setToolTipText("Change your saved delivery address and map pin");change.addActionListener(e->editDeliveryPin(restaurantForPin()));row.add(change,BorderLayout.EAST);
        group.add(row);panel.add(group);panel.add(Box.createVerticalStrut(12));
    }
    private void refreshCheckout(){
        if(checkoutSummary==null||customerName==null)return;
        if(deliveryAddress!=null)deliveryAddress.setText(savedAddress==null?"":savedAddress);
        for(JRadioButton rb:paymentRadioButtons){
            boolean selected=rb.getText().equals(payment)||(rb.getText().equals("PayMaya")&&payment.startsWith("Maya"));
            rb.setSelected(selected);
        }
        checkoutSummary.removeAll();FoodPlace place=cartRestaurant;BigDecimal sub=subtotal(),fee=place==null?BigDecimal.ZERO:BigDecimal.valueOf(place.deliveryFee),total=sub.add(fee);
        JLabel heading=label("Order summary",20,true,INK);heading.setAlignmentX(Component.CENTER_ALIGNMENT);heading.setHorizontalAlignment(SwingConstants.CENTER);checkoutSummary.add(heading);JLabel restaurant=label(place==null?"Choose items from a restaurant":place.name,13,false,MUTED);restaurant.setAlignmentX(Component.CENTER_ALIGNMENT);restaurant.setHorizontalAlignment(SwingConstants.CENTER);checkoutSummary.add(Box.createVerticalStrut(4));checkoutSummary.add(restaurant);checkoutSummary.add(Box.createVerticalStrut(16));
        if(cart.isEmpty()){JLabel empty=label("Your cart is empty.",14,false,MUTED);empty.setAlignmentX(Component.LEFT_ALIGNMENT);checkoutSummary.add(empty);}else for(CartLine line:cart){String itemText=line.quantity+"\u00D7 "+line.item.name+(line.customization.isBlank()?"":" ("+line.customization+")");JPanel item=new JPanel(new BorderLayout(12,0));item.setOpaque(false);JTextArea itemName=new JTextArea(itemText);itemName.setFont(font(14,false));itemName.setForeground(INK);itemName.setOpaque(false);itemName.setEditable(false);itemName.setFocusable(false);itemName.setLineWrap(true);itemName.setWrapStyleWord(true);itemName.setRows(Math.max(1,Math.min(3,(itemText.length()+35)/36)));item.add(itemName,BorderLayout.CENTER);JLabel itemPrice=label(money(line.total()),14,false,INK);itemPrice.setHorizontalAlignment(SwingConstants.RIGHT);item.add(itemPrice,BorderLayout.EAST);item.setMaximumSize(new Dimension(Integer.MAX_VALUE,Math.max(38,item.getPreferredSize().height)));checkoutSummary.add(item);checkoutSummary.add(Box.createVerticalStrut(9));}
        checkoutSummary.add(new JSeparator());checkoutSummary.add(Box.createVerticalStrut(9));checkoutSummary.add(checkoutAmountRow("Subtotal",money(sub),false));checkoutSummary.add(Box.createVerticalStrut(7));checkoutSummary.add(checkoutAmountRow("Delivery fee",money(fee),false));checkoutSummary.add(Box.createVerticalStrut(12));checkoutSummary.add(new JSeparator());checkoutSummary.add(Box.createVerticalStrut(12));checkoutSummary.add(checkoutAmountRow("Total",money(total),true));checkoutSummary.add(Box.createVerticalStrut(18));
        checkoutSummary.add(Box.createVerticalGlue());
        JButton placeOrder=UiStyles.primary("Place Order");placeOrder.setFont(font(16,true));placeOrder.setPreferredSize(new Dimension(520,56));placeOrder.setMaximumSize(new Dimension(Integer.MAX_VALUE,56));placeOrder.setAlignmentX(Component.CENTER_ALIGNMENT);placeOrder.setEnabled(!cart.isEmpty());placeOrder.addActionListener(e->placeOrder());checkoutSummary.add(placeOrder);JButton back=UiStyles.secondary("Cancel Order");back.setFont(font(16,true));back.setPreferredSize(new Dimension(520,52));back.setMaximumSize(new Dimension(Integer.MAX_VALUE,52));back.setAlignmentX(Component.CENTER_ALIGNMENT);back.addActionListener(e->showPage("Menu"));checkoutSummary.add(Box.createVerticalStrut(10));checkoutSummary.add(back);checkoutSummary.revalidate();checkoutSummary.repaint();
    }
    private JPanel checkoutAmountRow(String caption,String amount,boolean total){JPanel row=new JPanel(new BorderLayout(10,0));row.setOpaque(false);row.add(label(caption,total?18:14,total, total?INK:MUTED),BorderLayout.WEST);JLabel value=label(amount,total?18:14,total,INK);value.setHorizontalAlignment(SwingConstants.RIGHT);row.add(value,BorderLayout.EAST);row.setMaximumSize(new Dimension(Integer.MAX_VALUE,total?28:22));return row;}

    private JPanel buildOrders(){JPanel p=page("Orders",false);ordersPanel=vertical();p.add(scroll(ordersPanel),BorderLayout.CENTER);refreshOrders();return p;}
    private void refreshOrders(){
        if(ordersPanel==null)return;
        ordersDirty=false;ordersPanel.removeAll();
        List<FoodOrder> orders=new ArrayList<>(mapSimulation.orders());
        orders.sort(Comparator.comparingInt(FoodOrder::getId).reversed());
        if(orders.isEmpty()){
            JPanel empty=emptyState("No orders yet","Browse restaurants",()->showPage("Restaurants"),new Dimension(190,42));
            empty.setAlignmentX(Component.CENTER_ALIGNMENT);
            empty.setPreferredSize(new Dimension(520,180));
            empty.setMaximumSize(new Dimension(520,180));
            ordersPanel.add(Box.createVerticalGlue());
            ordersPanel.add(empty);
            ordersPanel.add(Box.createVerticalGlue());
        }
        else for(FoodOrder order:orders){
            RoundedPanel c=card(Color.WHITE,20);c.setLayout(new BorderLayout(0,16));
            c.setBorder(new EmptyBorder(22,24,20,24));c.setAlignmentX(Component.CENTER_ALIGNMENT);
            c.setMaximumSize(new Dimension(1440,Integer.MAX_VALUE));

            JPanel title=new JPanel();title.setOpaque(false);title.setLayout(new BoxLayout(title,BoxLayout.Y_AXIS));
            title.add(label("Order #"+order.getId(),20,true,INK));
            title.add(Box.createVerticalStrut(5));
            title.add(label(order.getRestaurant().name(),14,false,MUTED));
            DateTimeFormatter placedFormat=DateTimeFormatter.ofPattern("MMM d, yyyy '|' h:mm a");
            title.add(Box.createVerticalStrut(6));JLabel placed=label("Placed  |  "+order.getPlacedAt().format(placedFormat),12,false,MUTED);placed.setIcon(resourceIcon("placed.png",15,15));placed.setIconTextGap(7);title.add(placed);

            RoundedPanel status=new RoundedPanel(statusFill(order.getStatus()),20,statusBorder(order.getStatus()),1);
            status.setBorder(new EmptyBorder(8,12,8,12));
            JPanel badgeContents=new JPanel(new FlowLayout(FlowLayout.LEFT,7,0));badgeContents.setOpaque(false);
            badgeContents.add(new StatusDot(statusInk(order.getStatus())));badgeContents.add(label(statusName(order.getStatus()),12,true,statusInk(order.getStatus())));status.add(badgeContents);

            JPanel topMetrics=new JPanel(new GridLayout(1,3,0,0));topMetrics.setOpaque(false);
            JPanel paymentMetric=orderMetric("Payment method",order.getPaymentMethod(),"payment-method.png");
            JPanel total=orderMetric("Transaction total",money(order.getTotal()),"transaction-total.png");
            JPanel state=new JPanel(new GridBagLayout());state.setOpaque(false);state.add(status);
            paymentMetric.setBorder(new EmptyBorder(6,18,6,14));total.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0,1,0,1,new Color(225,228,234)),new EmptyBorder(6,18,6,18)));
            state.setBorder(new EmptyBorder(6,14,6,0));topMetrics.add(paymentMetric);topMetrics.add(total);topMetrics.add(state);

            JPanel heading=new JPanel(new BorderLayout(18,0));heading.setOpaque(false);heading.add(title,BorderLayout.CENTER);heading.add(topMetrics,BorderLayout.EAST);
            JPanel body=vertical();body.setOpaque(false);body.add(heading);
            if(order.getStatus()==OrderStatus.CANCELLED){body.add(Box.createVerticalStrut(14));body.add(cancelledNotice());body.add(Box.createVerticalStrut(14));}
            else{body.add(Box.createVerticalStrut(22));body.add(new OrderProgress(order.getStatus()));body.add(Box.createVerticalStrut(12));}
            String rider=order.getRider()==null?"Not assigned":order.getRider().getName();
            int remaining=mapSimulation.remainingNodes(order);
            RoundedPanel details=new RoundedPanel(new Color(247,248,251),22,null,0);details.setLayout(new GridLayout(1,3,0,0));
            JPanel customer=orderDetailCell("Customer",order.getCustomerName(),"customer.png");
            boolean demoAddress="Demo address".equals(order.getDeliveryAddress());
            JPanel address=orderDetailCell(demoAddress?"Address":"Delivery address",demoAddress?homeAddress(order.getDeliveryLocation()):order.getDeliveryAddress(),"location.png");
            if(!demoAddress){address.add(Box.createVerticalStrut(3));JLabel dropoff=label("Drop-off: "+homeAddress(order.getDeliveryLocation()),12,false,MUTED);dropoff.setAlignmentX(Component.LEFT_ALIGNMENT);address.add(dropoff);}
            String riderDetails=order.getStatus()==OrderStatus.CANCELLED?"No active delivery":rider+(order.getRider()==null?"":" | "+remaining+" cells remaining");
            JPanel riderCell=orderDetailCell("Rider",riderDetails,"rider.png");
            customer.setBorder(new EmptyBorder(15,17,15,14));address.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0,1,0,1,new Color(225,228,234)),new EmptyBorder(15,17,15,17)));riderCell.setBorder(new EmptyBorder(15,17,15,14));details.add(customer);details.add(address);details.add(riderCell);
            body.add(details);c.add(body,BorderLayout.CENTER);

            JPanel actions=new JPanel(new GridLayout(1,0,12,0));actions.setOpaque(false);actions.setBorder(new EmptyBorder(1,0,0,0));
            JButton detail=orderAction("Details / receipt",false,false);detail.setIcon(resourceIcon("details-receipt.png",15,15));detail.addActionListener(e->showOrderDetails(order));actions.add(detail);
            boolean active=order.getStatus()!=OrderStatus.DELIVERED&&order.getStatus()!=OrderStatus.CANCELLED;
            if(active){JButton track=orderAction("Track on map",true,false);track.setIcon(resourceIcon("location.png",15,15));track.addActionListener(e->{showPage("Map");deliveryMapPanel.start();});actions.add(track);
                if(order.getStatus()!=OrderStatus.OUT_FOR_DELIVERY){JButton cancel=orderAction("Cancel order",false,true);cancel.setIcon(resourceIcon("cancel.png",15,15));cancel.setToolTipText("Cancel before rider pickup");cancel.addActionListener(e->{int answer=JOptionPane.showConfirmDialog(frame,"Cancel order #"+order.getId()+"?","Cancel order",JOptionPane.YES_NO_OPTION);if(answer==JOptionPane.YES_OPTION){mapSimulation.cancelOrder(order.getId());showPage("Restaurants");}});actions.add(cancel);}}
            c.add(actions,BorderLayout.SOUTH);
            c.addComponentListener(new ComponentAdapter(){@Override public void componentResized(ComponentEvent e){boolean narrow=c.getWidth()<760;heading.removeAll();if(narrow){heading.setLayout(new BoxLayout(heading,BoxLayout.Y_AXIS));heading.add(title);heading.add(Box.createVerticalStrut(12));heading.add(topMetrics);topMetrics.setLayout(new GridLayout(0,1,0,4));}else{heading.setLayout(new BorderLayout(18,0));heading.add(title,BorderLayout.CENTER);heading.add(topMetrics,BorderLayout.EAST);topMetrics.setLayout(new GridLayout(1,3,0,0));}details.setLayout(new GridLayout(0,narrow?1:3,0,0));int actionCount=actions.getComponentCount();actions.setLayout(narrow?new GridLayout(actionCount,1,10,8):new GridLayout(1,actionCount,10,8));for(Component action:actions.getComponents())((JButton)action).setPreferredSize(new Dimension(narrow?Math.max(190,c.getWidth()-56):Math.max(130,(c.getWidth()-90)/Math.max(1,actionCount)),44));heading.revalidate();topMetrics.revalidate();details.revalidate();actions.revalidate();}});
            ordersPanel.add(c);ordersPanel.add(Box.createVerticalStrut(13));
        }
        ordersPanel.revalidate();ordersPanel.repaint();
    }
    private JPanel orderMetric(String caption,String value,String iconFile){JPanel panel=new JPanel();panel.setOpaque(false);panel.setLayout(new BoxLayout(panel,BoxLayout.Y_AXIS));JLabel title=label(caption,12,false,MUTED);title.setIcon(resourceIcon(iconFile,15,15));title.setIconTextGap(8);panel.add(title);panel.add(Box.createVerticalStrut(5));panel.add(label(value,15,true,INK));return panel;}
    private JPanel cancelledNotice(){
        JPanel notice=new JPanel(new BorderLayout(10,0));notice.setOpaque(true);notice.setBackground(new Color(255,244,244));notice.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(245,210,210)),new EmptyBorder(10,13,10,13)));
        JLabel icon=new JLabel(resourceIcon("cancel.png",15,15));JLabel message=label("This order was cancelled. No delivery is in progress.",13,true,new Color(153,62,62));notice.add(icon,BorderLayout.WEST);notice.add(message,BorderLayout.CENTER);notice.setAlignmentX(Component.LEFT_ALIGNMENT);return notice;
    }
    private JPanel orderDetailCell(String caption,String value,String iconFile){JPanel panel=new JPanel();panel.setOpaque(false);panel.setLayout(new BoxLayout(panel,BoxLayout.Y_AXIS));JLabel title=label(caption,13,false,MUTED);title.setIcon(resourceIcon(iconFile,15,15));title.setIconTextGap(8);title.setAlignmentX(Component.LEFT_ALIGNMENT);panel.add(title);panel.add(Box.createVerticalStrut(6));JTextArea text=new JTextArea(value);text.setRows(Math.max(1,Math.min(3,(value.length()+32)/33)));text.setEditable(false);text.setFocusable(false);text.setLineWrap(true);text.setWrapStyleWord(true);text.setOpaque(false);text.setForeground(INK);text.setFont(font(14,true));text.setAlignmentX(Component.LEFT_ALIGNMENT);panel.add(text);return panel;}
    private Icon resourceIcon(String file,int width,int height){
        if(file.equals("rider.png")||file.equals("cart.png")){
            try(InputStream input=Resources.open("/icons/"+file)){
                if(input!=null){
                    BufferedImage source=ImageIO.read(input),tinted=new BufferedImage(source.getWidth(),source.getHeight(),BufferedImage.TYPE_INT_ARGB);
                    int tint=file.equals("cart.png")?0xF6B93B:0x202321;
                    for(int y=0;y<source.getHeight();y++)for(int x=0;x<source.getWidth();x++){
                        int alpha=(source.getRGB(x,y)>>>24)&0xff;
                        tinted.setRGB(x,y,(alpha<<24)|tint);
                    }
                    return new ImageIcon(tinted.getScaledInstance(width,height,Image.SCALE_SMOOTH));
                }
            }catch(Exception ignored){ }
        }
        Icon icon=Resources.icon("/icons/"+file,width,height);
        return icon==null?new Icon(){@Override public int getIconWidth(){return width;}@Override public int getIconHeight(){return height;}@Override public void paintIcon(Component c,Graphics g,int x,int y){}}:icon;
    }
    private JButton orderAction(String text,boolean primary,boolean destructive){JButton button=primary?UiStyles.primary(text):UiStyles.secondary(text);button.putClientProperty(FlatClientProperties.BUTTON_TYPE,"roundRect");button.setPreferredSize(new Dimension(165,44));button.setMinimumSize(new Dimension(130,44));button.setFont(font(13,true));button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));button.setFocusPainted(false);button.setBorderPainted(true);button.setIcon(orderIcon(INK,primary?1:destructive?2:0));button.setIconTextGap(9);if(primary){button.setBackground(new Color(251,202,65));button.setForeground(INK);}else{button.setBackground(Color.WHITE);button.setForeground(INK);}return button;}
    private Icon orderIcon(Color color,int kind){return new Icon(){
        @Override public int getIconWidth(){return 17;}
        @Override public int getIconHeight(){return 17;}
        @Override public void paintIcon(Component c,Graphics graphics,int x,int y){
            Graphics2D g=(Graphics2D)graphics.create();g.setColor(color);g.setStroke(new BasicStroke(1.8f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
            switch(kind){
                case 1->{Path2D pin=new Path2D.Double();pin.moveTo(x+8.5,y+16);pin.curveTo(x+7,y+13,x+2,y+8.5,x+2,y+6);pin.curveTo(x+2,y+2,x+5,y+0.5,x+8.5,y+0.5);pin.curveTo(x+12,y+0.5,x+15,y+2,x+15,y+6);pin.curveTo(x+15,y+8.5,x+10,y+13,x+8.5,y+16);g.fill(pin);g.setColor(new Color(255,255,255,225));g.fillOval(x+6,y+4,5,5);}
                case 0->{g.drawRoundRect(x+3,y+1,x+11,y+15,2,2);g.drawLine(x+6,y+5,x+11,y+5);g.drawLine(x+6,y+8,x+11,y+8);g.drawLine(x+6,y+11,x+10,y+11);}
                case 2->{g.drawOval(x+2,y+2,12,12);g.drawLine(x+6,y+6,x+10,y+10);g.drawLine(x+10,y+6,x+6,y+10);}
                case 3->{g.fillOval(x+6,y+1,6,6);g.drawArc(x+2,y+7,14,10,0,180);}
                case 4->{g.drawOval(x+1,y+10,5,5);g.drawOval(x+11,y+10,5,5);g.drawLine(x+3,y+12,x+7,y+7);g.drawLine(x+7,y+7,x+13,y+12);g.drawLine(x+3,y+12,x+11,y+12);g.fillOval(x+7,y+1,4,4);}
                case 5->{g.drawRoundRect(x+1,y+3,15,11,2,2);g.drawLine(x+2,y+7,x+15,y+7);g.drawLine(x+4,y+11,x+8,y+11);}
                case 6->{g.drawRoundRect(x+2,y+3,14,12,2,2);g.drawRoundRect(x+1,y+1,11,4,2,2);g.drawOval(x+11,y+8,3,3);}
                case 7->{g.drawRoundRect(x+2,y+2,13,13,2,2);g.drawLine(x+2,y+6,x+15,y+6);g.drawLine(x+5,y+1,x+5,y+4);g.drawLine(x+12,y+1,x+12,y+4);g.drawLine(x+5,y+9,x+5,y+9);}
                default->{ }
            }
            g.dispose();
        }
    };}
    private static final class StatusDot extends JComponent{private final Color color;StatusDot(Color color){this.color=color;setPreferredSize(new Dimension(9,9));}@Override protected void paintComponent(Graphics graphics){Graphics2D g=(Graphics2D)graphics.create();g.setColor(color);g.fillOval(1,1,7,7);g.dispose();}}
    private static final class OrderProgress extends JPanel{
        private final OrderStatus status;
        private static final String[] NAMES={"Order placed","Confirmed","Out for delivery","Delivered"};
        OrderProgress(OrderStatus status){this.status=status;setOpaque(false);setPreferredSize(new Dimension(520,54));setMinimumSize(new Dimension(180,54));setBorder(new EmptyBorder(2,0,2,0));}
        @Override protected void paintComponent(Graphics graphics){
            super.paintComponent(graphics);Graphics2D g=(Graphics2D)graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            int current=switch(status){case PLACED->0;case CONFIRMED->1;case OUT_FOR_DELIVERY->2;case DELIVERED->3;case CANCELLED->-1;};
            Insets insets=getInsets();g.setFont(font(getWidth()<520?9:11,false));FontMetrics labelMetrics=g.getFontMetrics();int widest=0;for(String name:NAMES)widest=Math.max(widest,labelMetrics.stringWidth(name));
            int edge=Math.max(28,(widest+1)/2+6);int left=insets.left+edge,right=getWidth()-insets.right-edge;
            int centerY=insets.top+10,radius=10;int step=right-left;
            g.setStroke(new BasicStroke(2));g.setColor(new Color(222,226,232));g.drawLine(left,centerY,right,centerY);
            if(current>0){g.setColor(GREEN);g.drawLine(left,centerY,left+step*current/3,centerY);}
            for(int i=0;i<NAMES.length;i++){
                int x=left+step*i/3;boolean reached=current>=0&&i<=current;
                g.setColor(reached?GREEN:new Color(235,237,241));g.fillOval(x-radius,centerY-radius,radius*2,radius*2);
                g.setColor(reached?Color.WHITE:new Color(123,130,140));
                if(reached&&i<current){g.setStroke(new BasicStroke(2.2f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.drawLine(x-5,centerY,x-1,centerY+4);g.drawLine(x-1,centerY+4,x+6,centerY-4);}
                else{String number=Integer.toString(i+1);g.setFont(font(10,true));FontMetrics fm=g.getFontMetrics();g.drawString(number,x-fm.stringWidth(number)/2,centerY+(fm.getAscent()-fm.getDescent())/2);}
                g.setFont(font(getWidth()<520?9:11,false));FontMetrics fm=g.getFontMetrics();g.setColor(INK);g.drawString(NAMES[i],x-fm.stringWidth(NAMES[i])/2,centerY+radius+13);
            }
            g.dispose();
        }
    }
    private Color statusFill(OrderStatus status){return switch(status){case PLACED->new Color(245,246,247);case CONFIRMED->new Color(226,241,232);case OUT_FOR_DELIVERY->new Color(226,239,250);case DELIVERED->new Color(220,240,224);case CANCELLED->new Color(250,232,232);};}
    private Color statusBorder(OrderStatus status){return switch(status){case PLACED->new Color(225,228,231);case CONFIRMED->new Color(198,225,207);case OUT_FOR_DELIVERY->new Color(193,219,239);case DELIVERED->new Color(186,220,192);case CANCELLED->new Color(235,202,202);};}
    private Color statusInk(OrderStatus status){return switch(status){case PLACED->new Color(84,92,98);case CONFIRMED,DELIVERED->INK;case OUT_FOR_DELIVERY->new Color(40,91,132);case CANCELLED->new Color(153,62,62);};}
    private String statusName(OrderStatus status){return switch(status){case PLACED->"Order placed";case CONFIRMED->"Order confirmed";case OUT_FOR_DELIVERY->"Out for delivery";case DELIVERED->"Delivered";case CANCELLED->"Cancelled";};}
    private void showOrderDetails(FoodOrder o){
        JPanel receipt=new JPanel();receipt.setOpaque(false);receipt.setLayout(new BoxLayout(receipt,BoxLayout.Y_AXIS));receipt.setBorder(new EmptyBorder(12,16,12,16));
        JLabel heading=label("Order #"+o.getId(),22,true,INK);heading.setAlignmentX(Component.LEFT_ALIGNMENT);receipt.add(heading);receipt.add(Box.createVerticalStrut(4));
        JLabel restaurant=label(o.getRestaurant().name(),14,false,MUTED);restaurant.setAlignmentX(Component.LEFT_ALIGNMENT);receipt.add(restaurant);receipt.add(Box.createVerticalStrut(14));
        receipt.add(receiptEntry("Placed",o.getPlacedAt().format(DateTimeFormatter.ofPattern("MMM d, yyyy '|' h:mm a"))));
        receipt.add(receiptEntry("Items",o.getItem()));receipt.add(receiptEntry("Customer",o.getCustomerName()));receipt.add(receiptEntry("Phone",blankValue(o.getCustomerPhone())));
        String address="Demo address".equals(o.getDeliveryAddress())?homeAddress(o.getDeliveryLocation()):o.getDeliveryAddress();receipt.add(receiptEntry("Address",address));
        if(o.getDeliveryNote()!=null&&!o.getDeliveryNote().isBlank())receipt.add(receiptEntry("Delivery note",o.getDeliveryNote()));
        receipt.add(receiptEntry("Amount",money(o.getTotal())));receipt.add(receiptEntry("Payment method",o.getPaymentMethod()));receipt.add(receiptEntry("Status",statusName(o.getStatus())));
        receipt.setPreferredSize(new Dimension(440,receipt.getPreferredSize().height));JOptionPane.showMessageDialog(frame,receipt,"Order receipt",JOptionPane.PLAIN_MESSAGE);
    }
    private JPanel receiptEntry(String caption,String value){
        JPanel row=new JPanel(new BorderLayout(16,0));row.setOpaque(false);row.setBorder(new EmptyBorder(5,0,5,0));
        JLabel name=label(caption,12,true,MUTED);name.setPreferredSize(new Dimension(112,20));name.setVerticalAlignment(SwingConstants.TOP);row.add(name,BorderLayout.WEST);
        JTextArea detail=new JTextArea(blankValue(value));detail.setFont(font(13,false));detail.setForeground(INK);detail.setEditable(false);detail.setFocusable(false);detail.setLineWrap(true);detail.setWrapStyleWord(true);detail.setOpaque(false);row.add(detail,BorderLayout.CENTER);row.setAlignmentX(Component.LEFT_ALIGNMENT);return row;
    }
    private String blankValue(String value){return value==null||value.isBlank()?"-":value;}

    private JPanel buildSettings(){JPanel p=page("Settings",false);JPanel inner=vertical();CardLayout settingsLayout=new CardLayout();JPanel content=new JPanel(settingsLayout);content.setOpaque(false);content.setAlignmentX(Component.LEFT_ALIGNMENT);JPanel overview=buildSettingsOverview(()->settingsLayout.show(content,"Your Account"),()->settingsLayout.show(content,"Order Settings"),()->settingsLayout.show(content,"Delivery Address"));content.add(overview,"Overview");JPanel accountDetail=buildAccountSettings(()->settingsLayout.show(content,"Overview"));content.add(accountDetail,"Your Account");JPanel deliveryDetail=buildDeliverySettings(()->settingsLayout.show(content,"Overview"));content.add(deliveryDetail,"Delivery Address");JPanel orderDetail=buildOrderSettings(()->settingsLayout.show(content,"Overview"));content.add(orderDetail,"Order Settings");settingsLayout.show(content,"Overview");inner.add(content);refreshSettings();p.add(scroll(inner),BorderLayout.CENTER);return p;}
    private JPanel buildSettingsOverview(Runnable openAccount,Runnable openPayments,Runnable openDelivery){RoundedPanel panel=card(Color.WHITE,12);panel.setLayout(new BoxLayout(panel,BoxLayout.Y_AXIS));panel.setBorder(new EmptyBorder(20,22,20,22));panel.setAlignmentX(Component.LEFT_ALIGNMENT);panel.setMaximumSize(new Dimension(Integer.MAX_VALUE,560));JLabel accountHeading=label("Account",18,true,INK);accountHeading.setAlignmentX(Component.LEFT_ALIGNMENT);panel.add(accountHeading);panel.add(Box.createVerticalStrut(14));JPanel account=new JPanel(new BorderLayout(20,0));account.setOpaque(false);account.setBorder(new EmptyBorder(0,4,4,4));account.setAlignmentX(Component.LEFT_ALIGNMENT);JComponent avatar=new JComponent(){@Override protected void paintComponent(Graphics graphics){Graphics2D g=(Graphics2D)graphics.create();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);setImageRenderingQuality(g);int size=Math.min(getWidth(),getHeight());g.setClip(new Ellipse2D.Float(1,1,size-2,size-2));g.setColor(new Color(238,240,242));g.fillOval(1,1,size-2,size-2);if(profilePicture!=null){double scale=Math.max(size/(double)profilePicture.getWidth(),size/(double)profilePicture.getHeight());int w=(int)Math.round(profilePicture.getWidth()*scale),h=(int)Math.round(profilePicture.getHeight()*scale);g.drawImage(profilePicture,(size-w)/2,(size-h)/2,w,h,null);}else{g.setColor(INK);g.setFont(font(24,true));FontMetrics fm=g.getFontMetrics();String initial=profileName.isBlank()?"U":profileName.substring(0,1).toUpperCase(Locale.ROOT);g.drawString(initial,(size-fm.stringWidth(initial))/2,(size-fm.getHeight())/2+fm.getAscent());}g.setClip(null);g.setColor(BORDER);g.drawOval(1,1,size-2,size-2);g.dispose();}};avatar.setPreferredSize(new Dimension(84,84));avatar.setMinimumSize(new Dimension(84,84));avatar.setMaximumSize(new Dimension(84,84));account.add(avatar,BorderLayout.WEST);JPanel details=new JPanel(new GridLayout(1,2,24,0));details.setOpaque(false);JPanel nameBlock=vertical();nameBlock.add(label("Name",14,true,INK));nameBlock.add(Box.createVerticalStrut(4));nameBlock.add(label(profileName,14,false,MUTED));JPanel emailBlock=vertical();emailBlock.add(label("Email",14,true,INK));emailBlock.add(Box.createVerticalStrut(4));emailBlock.add(label(profileEmail,14,false,MUTED));details.add(nameBlock);details.add(emailBlock);account.add(details,BorderLayout.CENTER);JButton edit=UiStyles.secondary("Edit");edit.addActionListener(e->openAccount.run());account.add(edit,BorderLayout.EAST);panel.add(account);panel.add(Box.createVerticalStrut(18));panel.add(settingsDivider());panel.add(Box.createVerticalStrut(20));JLabel orderHeading=label("Order Settings",18,true,INK);orderHeading.setAlignmentX(Component.LEFT_ALIGNMENT);panel.add(orderHeading);panel.add(Box.createVerticalStrut(12));panel.add(settingsOption("payment-method.png","Manage your payment methods",openPayments));panel.add(Box.createVerticalStrut(8));panel.add(settingsOption("location.png","Delivery Preferences",openDelivery));panel.add(Box.createVerticalStrut(16));return panel;}
    private JComponent settingsDivider(){JPanel divider=new JPanel();divider.setOpaque(true);divider.setBackground(BORDER);divider.setMaximumSize(new Dimension(Integer.MAX_VALUE,1));divider.setPreferredSize(new Dimension(1,1));divider.setAlignmentX(Component.LEFT_ALIGNMENT);return divider;}
    private JPanel settingsOption(String iconFile,String title,Runnable action){JPanel row=new JPanel(new BorderLayout(16,0));row.setOpaque(false);row.setBorder(new EmptyBorder(7,0,7,0));row.setMaximumSize(new Dimension(Integer.MAX_VALUE,54));row.setAlignmentX(Component.LEFT_ALIGNMENT);RoundedPanel tile=card(YELLOW,8);tile.setLayout(new GridBagLayout());tile.setPreferredSize(new Dimension(40,40));tile.setMinimumSize(new Dimension(40,40));tile.setMaximumSize(new Dimension(40,40));Icon icon=resourceIcon(iconFile,18,18);if(icon!=null)tile.add(new JLabel(icon));row.add(tile,BorderLayout.WEST);JLabel text=label(title,14,true,INK);row.add(text,BorderLayout.CENTER);JLabel arrow=label("›",24,false,MUTED);arrow.setHorizontalAlignment(SwingConstants.CENTER);arrow.setPreferredSize(new Dimension(28,40));row.add(arrow,BorderLayout.EAST);row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));row.setToolTipText("Open "+title);row.addMouseListener(new MouseAdapter(){@Override public void mouseClicked(MouseEvent e){action.run();}@Override public void mouseEntered(MouseEvent e){text.setForeground(GREEN);}@Override public void mouseExited(MouseEvent e){text.setForeground(INK);}});return row;}
    private JPanel settingsCard(String title,String a,String b){RoundedPanel c=card(Color.WHITE,12);c.setLayout(new BoxLayout(c,BoxLayout.Y_AXIS));c.setBorder(new EmptyBorder(16,18,16,18));c.add(label(title,18,true,INK));c.add(Box.createVerticalStrut(8));c.add(label(a,14,false,INK));c.add(label(b,13,false,MUTED));return c;}
    private JPanel settingsCardClickable(String title,String a,String b,Runnable action){RoundedPanel c=(RoundedPanel)settingsCard(title,a,b);c.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));c.setToolTipText("Open "+title);c.setPreferredSize(new Dimension(0,112));c.setMinimumSize(new Dimension(0,112));c.setMaximumSize(new Dimension(Integer.MAX_VALUE,112));c.addMouseListener(new MouseAdapter(){@Override public void mouseClicked(MouseEvent e){action.run();}});return c;}
    private JPanel settingsAccountCard(Runnable action){RoundedPanel card=card(Color.WHITE,12);card.setLayout(new BorderLayout(14,0));card.setBorder(new EmptyBorder(16,18,16,18));card.setPreferredSize(new Dimension(0,112));card.setMinimumSize(new Dimension(0,112));card.setMaximumSize(new Dimension(Integer.MAX_VALUE,112));card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));card.setToolTipText("Open Your account");card.addMouseListener(new MouseAdapter(){@Override public void mouseClicked(MouseEvent e){action.run();}});
        settingsAccountPicture=new JComponent(){@Override protected void paintComponent(Graphics graphics){Graphics2D g=(Graphics2D)graphics.create();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);setImageRenderingQuality(g);int size=Math.min(getWidth(),getHeight());g.setClip(new Ellipse2D.Float(1,1,size-2,size-2));g.setColor(new Color(238,240,242));g.fillOval(1,1,size-2,size-2);if(profilePicture!=null){double scale=Math.max(size/(double)profilePicture.getWidth(),size/(double)profilePicture.getHeight());int width=(int)Math.round(profilePicture.getWidth()*scale),height=(int)Math.round(profilePicture.getHeight()*scale);g.drawImage(profilePicture,(size-width)/2,(size-height)/2,width,height,null);}else{g.setColor(INK);g.setFont(font(18,true));FontMetrics fm=g.getFontMetrics();String initial=profileName.isBlank()?"U":profileName.substring(0,1).toUpperCase(Locale.ROOT);g.drawString(initial,(size-fm.stringWidth(initial))/2,(size-fm.getHeight())/2+fm.getAscent());}g.setClip(null);g.setColor(BORDER);g.drawOval(1,1,size-2,size-2);g.dispose();}};settingsAccountPicture.setPreferredSize(new Dimension(64,64));settingsAccountPicture.setMinimumSize(new Dimension(64,64));settingsAccountPicture.setMaximumSize(new Dimension(64,64));card.add(settingsAccountPicture,BorderLayout.WEST);
        JPanel text=vertical();text.add(label("Your account",18,true,INK));text.add(Box.createVerticalStrut(6));settingsAccountNameEmailLabel=new JTextArea(profileName+" | "+profileEmail);settingsAccountNameEmailLabel.setFont(font(14,false));settingsAccountNameEmailLabel.setForeground(INK);settingsAccountNameEmailLabel.setOpaque(false);settingsAccountNameEmailLabel.setEditable(false);settingsAccountNameEmailLabel.setFocusable(false);settingsAccountNameEmailLabel.setLineWrap(true);settingsAccountNameEmailLabel.setWrapStyleWord(true);settingsAccountNameEmailLabel.setAlignmentX(Component.LEFT_ALIGNMENT);text.add(settingsAccountNameEmailLabel);card.add(text,BorderLayout.CENTER);return card;}
    private JPanel buildAccountSettings(Runnable back){RoundedPanel panel=card(Color.WHITE,12);panel.setLayout(new BoxLayout(panel,BoxLayout.Y_AXIS));panel.setBorder(new EmptyBorder(16,18,16,18));panel.setMaximumSize(new Dimension(Integer.MAX_VALUE,360));JButton backButton=backNavigationButton("Settings",back);JPanel backToolbar=new JPanel(new BorderLayout());backToolbar.setOpaque(false);backToolbar.add(backButton,BorderLayout.WEST);JPanel identity=new JPanel(new FlowLayout(FlowLayout.LEFT,16,0));identity.setOpaque(false);identity.setAlignmentX(Component.LEFT_ALIGNMENT);JComponent picture=new JComponent(){@Override protected void paintComponent(Graphics graphics){Graphics2D g=(Graphics2D)graphics.create();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);setImageRenderingQuality(g);int size=Math.min(getWidth(),getHeight());g.setClip(new Ellipse2D.Float(1,1,size-2,size-2));g.setColor(new Color(238,240,242));g.fillOval(1,1,size-2,size-2);if(profilePicture!=null){double scale=Math.max(size/(double)profilePicture.getWidth(),size/(double)profilePicture.getHeight());int width=(int)Math.round(profilePicture.getWidth()*scale),height=(int)Math.round(profilePicture.getHeight()*scale);g.drawImage(profilePicture,(size-width)/2,(size-height)/2,width,height,null);}else{g.setColor(INK);g.setFont(font(28,true));FontMetrics fm=g.getFontMetrics();String initial=profileName.isBlank()?"U":profileName.substring(0,1).toUpperCase(Locale.ROOT);g.drawString(initial,(size-fm.stringWidth(initial))/2,(size-fm.getHeight())/2+fm.getAscent());}g.setClip(null);g.setColor(BORDER);g.drawOval(1,1,size-2,size-2);g.dispose();}};picture.setPreferredSize(new Dimension(92,92));picture.setMinimumSize(new Dimension(92,92));picture.setMaximumSize(new Dimension(92,92));identity.add(picture);JPanel pictureControls=vertical();pictureControls.add(label("Profile picture",14,true,INK));pictureControls.add(Box.createVerticalStrut(8));JButton upload=UiStyles.secondary("Upload / Change");upload.addActionListener(e->{JFileChooser chooser=new JFileChooser();chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Images","jpg","jpeg","png","gif","bmp"));if(chooser.showOpenDialog(frame)==JFileChooser.APPROVE_OPTION){try{BufferedImage selectedImage=ImageIO.read(chooser.getSelectedFile());if(selectedImage!=null){profilePicture=selectedImage;PREFS.put("profilePicture",chooser.getSelectedFile().getAbsolutePath());PREFS.flush();picture.revalidate();picture.repaint();updateSettingsAccountCard();JOptionPane.showMessageDialog(frame,"Profile picture saved.","Profile picture",JOptionPane.INFORMATION_MESSAGE);}else JOptionPane.showMessageDialog(frame,"The selected file is not a supported image.","Profile picture",JOptionPane.WARNING_MESSAGE);}catch(Exception ex){JOptionPane.showMessageDialog(frame,"Could not load that image.","Profile picture",JOptionPane.ERROR_MESSAGE);}}});pictureControls.add(upload);identity.add(pictureControls);panel.add(identity);panel.add(Box.createVerticalStrut(14));JTextField nameField=new JTextField(profileName);nameField.setFont(font(14,false));JTextField emailField=new JTextField(profileEmail);emailField.setFont(font(14,false));addField(panel,"Name",nameField,"Enter account name");panel.add(Box.createVerticalStrut(8));addField(panel,"Email",emailField,"Enter email address");panel.add(Box.createVerticalStrut(10));JPanel actions=new JPanel(new FlowLayout(FlowLayout.LEFT,8,0));actions.setOpaque(false);actions.setAlignmentX(Component.LEFT_ALIGNMENT);JButton save=UiStyles.primary("Save Changes");save.addActionListener(e->{String name=nameField.getText().trim(),email=emailField.getText().trim();if(name.isEmpty()||email.isEmpty()){JOptionPane.showMessageDialog(frame,"Name and email are required.","Account details",JOptionPane.WARNING_MESSAGE);return;}profileName=name;profileEmail=email;if(customerName!=null)customerName.setText(name);if(persistProfile()){updateSettingsAccountCard();JOptionPane.showMessageDialog(frame,"Account changes saved.","Account details",JOptionPane.INFORMATION_MESSAGE);}else JOptionPane.showMessageDialog(frame,"Could not save account changes.","Account details",JOptionPane.ERROR_MESSAGE);});JButton discard=UiStyles.secondary("Discard");discard.addActionListener(e->{nameField.setText(profileName);emailField.setText(profileEmail);JOptionPane.showMessageDialog(frame,"Unsaved changes discarded.","Account details",JOptionPane.INFORMATION_MESSAGE);});actions.add(save);actions.add(discard);panel.add(actions);JScrollPane accountScroll=new JScrollPane(panel,ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);accountScroll.setBorder(BorderFactory.createEmptyBorder());accountScroll.setOpaque(false);accountScroll.getViewport().setOpaque(false);accountScroll.getViewport().setBackground(MAIN);accountScroll.getVerticalScrollBar().setUnitIncrement(18);accountScroll.setPreferredSize(new Dimension(720,360));accountScroll.setMinimumSize(new Dimension(320,360));accountScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE,360));JPanel wrapper=vertical();wrapper.setAlignmentX(Component.LEFT_ALIGNMENT);wrapper.setMaximumSize(new Dimension(Integer.MAX_VALUE,400));wrapper.add(backToolbar);wrapper.add(Box.createVerticalStrut(18));wrapper.add(accountScroll);return wrapper;}
    private JPanel buildDeliverySettings(Runnable back){RoundedPanel panel=card(Color.WHITE,12);panel.setLayout(new BoxLayout(panel,BoxLayout.Y_AXIS));panel.setBorder(new EmptyBorder(16,18,16,18));panel.setMaximumSize(new Dimension(Integer.MAX_VALUE,200));JButton backButton=backNavigationButton("Settings",back);backButton.setAlignmentX(Component.LEFT_ALIGNMENT);panel.add(label("Delivery address & pin",18,true,INK));panel.add(Box.createVerticalStrut(8));settingsAddressLabel=label("",14,false,INK);settingsPinLabel=label("",13,false,MUTED);panel.add(settingsAddressLabel);panel.add(settingsPinLabel);panel.add(Box.createVerticalStrut(10));JButton changeAddress=UiStyles.secondary("Change address & pin");changeAddress.setAlignmentX(Component.LEFT_ALIGNMENT);changeAddress.addActionListener(e->editDeliveryPin(restaurantForPin()));panel.add(changeAddress);JPanel wrapper=vertical();wrapper.setAlignmentX(Component.LEFT_ALIGNMENT);wrapper.add(backButton);wrapper.add(Box.createVerticalStrut(18));wrapper.add(panel);return wrapper;}
    private JPanel buildOrderSettings(Runnable back){RoundedPanel panel=card(Color.WHITE,12);panel.setLayout(new BoxLayout(panel,BoxLayout.Y_AXIS));panel.setBorder(new EmptyBorder(16,18,16,18));panel.setMaximumSize(new Dimension(Integer.MAX_VALUE,260));JButton backButton=backNavigationButton("Settings",back);backButton.setAlignmentX(Component.LEFT_ALIGNMENT);panel.add(label("Payment methods",18,true,INK));panel.add(Box.createVerticalStrut(8));ButtonGroup settingsPayments=new ButtonGroup();JLabel selectedLabel=label("Selected: "+payment,13,false,MUTED);selectedLabel.setAlignmentX(Component.LEFT_ALIGNMENT);for(String method:List.of("Cash on delivery","GCash","PayMaya")){JRadioButton rb=new JRadioButton();rb.setFont(font(14,false));rb.setOpaque(false);rb.setSelected(method.equals(payment)||method.equals("PayMaya")&&payment.startsWith("Maya"));rb.setActionCommand(method);settingsPayments.add(rb);JPanel option=new JPanel(new BorderLayout(8,0));option.setOpaque(false);option.setAlignmentX(Component.LEFT_ALIGNMENT);option.setMaximumSize(new Dimension(Integer.MAX_VALUE,42));JPanel selection=vertical();selection.setLayout(new FlowLayout(FlowLayout.LEFT,8,0));selection.setAlignmentX(Component.LEFT_ALIGNMENT);selection.add(rb);Icon logo=paymentMethodIcon(method,paymentIconSize(method),paymentIconSize(method));if(logo!=null)selection.add(paymentIconSlot(logo));selection.add(label(method,14,false,INK));option.add(selection,BorderLayout.CENTER);option.addMouseListener(new MouseAdapter(){@Override public void mouseClicked(MouseEvent e){rb.doClick();}});panel.add(option);panel.add(Box.createVerticalStrut(5));rb.addActionListener(e->{payment=method;PREFS.put("paymentMethod",method);try{PREFS.flush();}catch(Exception ignored){}selectedLabel.setText("Selected: "+method);refreshCheckout();});}panel.add(Box.createVerticalStrut(8));panel.add(selectedLabel);JPanel wrapper=vertical();wrapper.setAlignmentX(Component.LEFT_ALIGNMENT);wrapper.add(backButton);wrapper.add(Box.createVerticalStrut(18));wrapper.add(panel);return wrapper;}
    private int paymentIconSize(String method){return switch(method){case "Cash on delivery"->20;case "GCash"->20;case "PayMaya"->28;default->24;};}
    private JPanel paymentRadioSlot(JRadioButton radio){JPanel slot=new JPanel(new GridBagLayout());slot.setOpaque(false);slot.setPreferredSize(new Dimension(28,28));slot.setMinimumSize(new Dimension(28,28));slot.setMaximumSize(new Dimension(28,28));slot.add(radio);return slot;}
    private JPanel paymentIconSlot(Icon icon){JPanel slot=new JPanel(new GridBagLayout());slot.setOpaque(false);slot.setPreferredSize(new Dimension(28,28));slot.setMinimumSize(new Dimension(28,28));slot.setMaximumSize(new Dimension(28,28));JLabel image=new JLabel(icon);image.setHorizontalAlignment(SwingConstants.CENTER);image.setVerticalAlignment(SwingConstants.CENTER);slot.add(image);return slot;}

    private void loadDeliveryPin(){
        try{
            savedAddress=PREFS.get("deliveryAddress","");
            profileName=PREFS.get("profileName","Alex Morgan");
            profileEmail=PREFS.get("profileEmail","alex@example.com");
            payment=PREFS.get("paymentMethod","Cash on delivery");
            savedPhone=PREFS.get("customerPhone","09175550101");
            savedHomeIndex=PREFS.getInt("deliveryHome",-1);
            if(savedHomeIndex<0){
                String raw=PREFS.get("deliveryPin","").trim();
                if(!raw.isEmpty()){
                    String[] parts=raw.split(",");
                    if(parts.length==2){
                        Location legacy=new Location(Integer.parseInt(parts[0].trim()),Integer.parseInt(parts[1].trim()));
                        savedHomeIndex=mapSimulation.dropoffs().indexOf(legacy);
                        if(savedHomeIndex<0)savedHomeIndex=DemoMapLayout.DROPOFFS.indexOf(legacy);
                    }
                }
            }
            syncSavedPin();
        }catch(IllegalArgumentException|SecurityException ex){savedAddress="";savedPin=null;savedHomeIndex=-1;}
    }
    private void persistDeliveryPin(){
        try{
            PREFS.put("deliveryAddress",savedAddress==null?"":savedAddress);
            if(savedHomeIndex<0)PREFS.remove("deliveryHome");else PREFS.putInt("deliveryHome",savedHomeIndex);
            PREFS.remove("deliveryPin");
            PREFS.flush();
        }catch(BackingStoreException|IllegalArgumentException|SecurityException ignored){}
    }
    private void loadProfilePicture(){try{String path=PREFS.get("profilePicture","");if(!path.isBlank())profilePicture=ImageIO.read(new File(path));}catch(Exception ignored){profilePicture=null;}}
    private boolean persistProfile(){try{PREFS.put("profileName",profileName);PREFS.put("profileEmail",profileEmail);PREFS.flush();return true;}catch(Exception ignored){return false;}}
    private void updateSettingsAccountCard(){if(settingsAccountNameEmailLabel!=null){settingsAccountNameEmailLabel.setText(profileName+" | "+profileEmail);settingsAccountNameEmailLabel.revalidate();settingsAccountNameEmailLabel.repaint();}if(settingsAccountPicture!=null){settingsAccountPicture.revalidate();settingsAccountPicture.repaint();}}
    private void syncSavedPin(){
        List<Location> homes=mapSimulation.dropoffs();
        Location updated=savedHomeIndex>=0&&savedHomeIndex<homes.size()?homes.get(savedHomeIndex):null;
        boolean moved=!java.util.Objects.equals(updated,savedPin);
        savedPin=updated;
        if(moved&&currentPage.equals("Settings"))refreshSettings();
    }
    private String restaurantForPin(){return cartRestaurant!=null?cartRestaurant.name:selected.name;}
    private boolean editDeliveryPin(String restaurant){
        DeliveryPinDialog.Result result=new DeliveryPinDialog(frame,mapSimulation,restaurant,savedAddress,savedPin).open();
        if(result==null)return false;
        savedAddress=result.address();
        savedHomeIndex=mapSimulation.dropoffs().indexOf(result.pin());
        if(savedHomeIndex<0)savedHomeIndex=DemoMapLayout.DROPOFFS.indexOf(result.pin());
        syncSavedPin();
        persistDeliveryPin();refreshCheckout();refreshSettings();return true;
    }
    private void refreshSettings(){
        if(settingsAddressLabel==null)return;
        settingsAddressLabel.setText(savedAddress==null||savedAddress.isBlank()?"No delivery address saved yet.":savedAddress);
        settingsPinLabel.setText(savedHomeIndex<0||savedPin==null?"Choose Node A, Node B, or Node C at checkout.":"Pinned to "+pinnedHomeSummary(savedPin,restaurantForPin())+". New orders use this pin.");
    }
    private String homeAddress(Location pin){
        int i=mapSimulation.dropoffs().indexOf(pin);
        if(i<0)i=DemoMapLayout.DROPOFFS.indexOf(pin);
        return i<0?"Fixed delivery node":DemoMapLayout.HOME_ADDRESS_LABELS.get(i);
    }
    private String pinnedHomeSummary(Location pin,String restaurant){
        int ri=DemoMapLayout.RESTAURANT_NAMES.indexOf(restaurant);
        int hi=mapSimulation.dropoffs().indexOf(pin);
        if(ri<0||hi<0)return homeAddress(pin);
        List<com.foodfinda.models.Restaurant> spots=mapSimulation.restaurants();
        Location origin=ri<spots.size()?spots.get(ri).location():DemoMapLayout.RESTAURANTS.get(ri);
        int cost=new DijkstraRouter().route(mapSimulation.grid(),origin,pin).totalCost();
        return homeAddress(pin)+" "+String.format(Locale.ROOT,"\u00B7 %.1f km \u00B7 %d min",cost*.25,cost*2);
    }
    private Icon paymentMethodIcon(String method,int width,int height){
        if(method.equals("Cash on delivery")){
            try(InputStream input=Resources.open("/icons/rider.png")){
                BufferedImage source=ImageIO.read(input);
                if(source!=null){
                    BufferedImage tinted=new BufferedImage(source.getWidth(),source.getHeight(),BufferedImage.TYPE_INT_ARGB);
                    for(int y=0;y<source.getHeight();y++)for(int x=0;x<source.getWidth();x++){
                        int alpha=(source.getRGB(x,y)>>>24)&0xff;
                        tinted.setRGB(x,y,(alpha<<24)|0x2A5B43);
                    }
                    return new ImageIcon(tinted.getScaledInstance(width,height,Image.SCALE_SMOOTH));
                }
            }catch(Exception ignored){ }
        }
        String path=switch(method){case "GCash"->"/images/payment/gcash.png";case "PayMaya"->"/images/payment/paymaya.png";default->null;};
        return path==null?null:Resources.icon(path,width,height);
    }
    private void addToCart(FoodItem item,int quantity,String size,double sizeExtra,List<String> addOns){if(quantity<=0)return;if(cartRestaurant!=null&&!cartRestaurant.name.equals(selected.name)&&!cart.isEmpty()){int answer=JOptionPane.showConfirmDialog(frame,"Clear the cart and start a new order from "+selected.name+"?","Change restaurant",JOptionPane.YES_NO_OPTION);if(answer!=JOptionPane.YES_OPTION)return;cart.clear();}cartRestaurant=selected;String customization=(size.equals("Regular")&&addOns.isEmpty())?"":size+(addOns.isEmpty()?"":" | "+String.join(", ",addOns));String productKey=selected.name+"::"+item.category+"::"+item.name+"::"+item.image;BigDecimal unitPrice=BigDecimal.valueOf(item.price).add(BigDecimal.valueOf(sizeExtra)).add(BigDecimal.valueOf(addOns.size()*20L));CartLine line=cart.stream().filter(x->x.productKey.equals(productKey)&&x.customization.equals(customization)).findFirst().orElse(null);if(line==null)cart.add(new CartLine(productKey,item,quantity,customization,unitPrice));else line.quantity=Math.addExact(line.quantity,quantity);refreshCartState();}
    private void refreshCartState(){if(cart.isEmpty())cartRestaurant=null;updateCartCount();refreshMenu();refreshCheckout();rebuildSidebar();}
    private JButton dialogCloseButton(String accessibleName,Runnable closeAction){boolean[] hovered={false};JButton button=new JButton("\u00D7"){@Override protected void paintComponent(Graphics graphics){Graphics2D g=(Graphics2D)graphics.create();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);if(hovered[0]){g.setColor(new Color(245,246,247));g.fillOval(1,1,getWidth()-2,getHeight()-2);}g.setColor(getForeground());g.setFont(getFont());FontMetrics metrics=g.getFontMetrics();String text=getText();g.drawString(text,(getWidth()-metrics.stringWidth(text))/2,(getHeight()-metrics.getHeight())/2+metrics.getAscent());g.dispose();}};button.setFont(font(20,false));button.setForeground(MUTED);button.setContentAreaFilled(false);button.setOpaque(false);button.setBorderPainted(false);button.setFocusPainted(false);button.setPreferredSize(new Dimension(30,30));button.setMinimumSize(new Dimension(30,30));button.setMaximumSize(new Dimension(30,30));button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));button.getAccessibleContext().setAccessibleName(accessibleName);button.addMouseListener(new MouseAdapter(){@Override public void mouseEntered(MouseEvent e){hovered[0]=true;button.repaint();}@Override public void mouseExited(MouseEvent e){hovered[0]=false;button.repaint();}});button.addActionListener(e->closeAction.run());return button;}
    static List<String> addOnsFor(String category,String name){String c=category.toLowerCase(Locale.ROOT),n=name.toLowerCase(Locale.ROOT);boolean none=c.contains("dessert")||c.contains("halo-halo")||c.contains("mccafe")||c.contains("drinks")||c.contains("inumin")||c.contains("palabok")||c.contains("lumpia")||c.contains("party")||c.contains("family")||c.contains("buddy")||c.contains("group")||c.contains("happy meal")||c.contains("super meal")||n.contains("coke")||n.contains("sprite")||n.contains("iced tea")||n.contains("gulaman")||n.contains("sundae")||n.contains("pie")||n.contains("flurry")||n.contains("float")||n.contains("extra rice")||n.contains("plain rice")||n.contains("java rice")||n.contains("gravy")||n.contains("soup")||n.contains("oil")||n.contains("toyomansi")||n.contains("vinegar");if(none)return List.of();if(c.contains("burger")||c.contains("pasta")||c.contains("spaghetti")||c.contains("rice bowl")||c.contains("fries"))return List.of("Extra cheese","Extra sauce");if(c.contains("chicken")||c.contains("inasal")||c.contains("bbq")||c.contains("sisig")||c.contains("liempo")||c.contains("sulit")||c.contains("mcsaver")||c.contains("meal"))return List.of("Extra sauce");return List.of();}
    private static List<String> addOnsFor(FoodItem item){return addOnsFor(item.category,item.name);}
    private void showItemDialog(FoodItem item){
        JDialog d=new JDialog(frame,true);d.setTitle("Customize item");d.setUndecorated(true);d.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        Dimension screen=Toolkit.getDefaultToolkit().getScreenSize();int width=Math.min(500,screen.width-48);int contentWidth=Math.max(280,width-56);
        RoundedPanel content=new RoundedPanel(Color.WHITE,18,new Color(230,233,236),1);content.setLayout(new BorderLayout(0,14));content.setBorder(new EmptyBorder(18,20,18,20));
        JPanel dialogHeader=new JPanel(new BorderLayout(12,0));dialogHeader.setOpaque(false);JLabel dialogTitle=label("Customize item",15,true,INK);dialogHeader.add(dialogTitle,BorderLayout.CENTER);JButton dialogClose=dialogCloseButton("Close customization",d::dispose);dialogHeader.add(dialogClose,BorderLayout.EAST);content.add(dialogHeader,BorderLayout.NORTH);

        int productImageSize=Math.min(contentWidth,260);ProductImage productImage=new ProductImage(item.image);productImage.setPreferredSize(new Dimension(productImageSize,productImageSize));productImage.setMinimumSize(new Dimension(productImageSize,productImageSize));productImage.setMaximumSize(new Dimension(productImageSize,productImageSize));
        JPanel options=new ResponsivePanel();options.setOpaque(false);options.setLayout(new BoxLayout(options,BoxLayout.Y_AXIS));options.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel imageSlot=new JPanel(new GridBagLayout());imageSlot.setOpaque(false);imageSlot.setPreferredSize(new Dimension(contentWidth,productImageSize));imageSlot.setMinimumSize(new Dimension(contentWidth,productImageSize));imageSlot.setMaximumSize(new Dimension(contentWidth,productImageSize));imageSlot.setAlignmentX(Component.LEFT_ALIGNMENT);imageSlot.add(productImage);options.add(imageSlot);options.add(Box.createVerticalStrut(14));
        int sectionWidth=Math.max(260,contentWidth-14);
        JPanel info=new JPanel();info.setOpaque(false);info.setLayout(new BoxLayout(info,BoxLayout.Y_AXIS));info.setAlignmentX(Component.LEFT_ALIGNMENT);info.setMaximumSize(new Dimension(sectionWidth,Integer.MAX_VALUE));
        JTextArea name=new JTextArea(item.name);name.setFont(font(21,true));name.setForeground(INK);name.setOpaque(false);name.setEditable(false);name.setFocusable(false);name.setLineWrap(true);name.setWrapStyleWord(true);name.setRows(Math.max(1,Math.min(3,(item.name.length()+31)/32)));name.setAlignmentX(Component.LEFT_ALIGNMENT);name.setPreferredSize(new Dimension(sectionWidth,name.getPreferredSize().height));name.setMaximumSize(new Dimension(sectionWidth,78));
        JTextArea description=new JTextArea(item.description);description.setFont(font(13,false));description.setForeground(MUTED);description.setOpaque(false);description.setEditable(false);description.setFocusable(false);description.setLineWrap(true);description.setWrapStyleWord(true);description.setRows(Math.max(1,Math.min(3,(item.description.length()+48)/49)));description.setAlignmentX(Component.LEFT_ALIGNMENT);description.setPreferredSize(new Dimension(sectionWidth,description.getPreferredSize().height));description.setMaximumSize(new Dimension(sectionWidth,54));
        info.add(name);info.add(Box.createVerticalStrut(5));info.add(description);info.setPreferredSize(new Dimension(sectionWidth,info.getPreferredSize().height));options.add(info);options.add(Box.createVerticalStrut(18));

        List<String> addOnOptions=addOnsFor(item);
        List<JCheckBox> toppings=new ArrayList<>();
        if(!addOnOptions.isEmpty()){
            JLabel addOnLabel=label("Add-ons",14,true,INK);addOnLabel.setAlignmentX(Component.LEFT_ALIGNMENT);addOnLabel.setPreferredSize(new Dimension(sectionWidth,20));addOnLabel.setMaximumSize(new Dimension(sectionWidth,20));options.add(addOnLabel);options.add(Box.createVerticalStrut(3));
            options.add(Box.createVerticalStrut(7));
            JPanel extras=new JPanel();extras.setOpaque(false);extras.setLayout(new BoxLayout(extras,BoxLayout.Y_AXIS));extras.setAlignmentX(Component.LEFT_ALIGNMENT);extras.setMaximumSize(new Dimension(sectionWidth,Integer.MAX_VALUE));
            for(String option:addOnOptions){
                JCheckBox checkbox=new JCheckBox(option);checkbox.setFont(font(13,false));checkbox.setOpaque(false);checkbox.setFocusPainted(false);checkbox.setIcon(new ChoiceCheckIcon(false));checkbox.setSelectedIcon(new ChoiceCheckIcon(true));checkbox.setIconTextGap(10);toppings.add(checkbox);
                JPanel row=new JPanel(new BorderLayout(8,0)){@Override protected void paintComponent(Graphics graphics){Graphics2D g=(Graphics2D)graphics.create();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.setColor(getBackground());g.fillRoundRect(0,0,getWidth()-1,getHeight()-1,16,16);g.dispose();super.paintComponent(graphics);}};row.setOpaque(false);row.setBackground(Color.WHITE);row.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(228,231,234),1,true),new EmptyBorder(7,11,7,11)));row.setPreferredSize(new Dimension(sectionWidth,42));row.setMinimumSize(new Dimension(sectionWidth,42));row.setMaximumSize(new Dimension(sectionWidth,42));row.setAlignmentX(Component.LEFT_ALIGNMENT);
                JLabel priceTag=label("+ PHP 20",12,false,MUTED);priceTag.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));priceTag.addMouseListener(new MouseAdapter(){@Override public void mouseClicked(MouseEvent e){checkbox.doClick();}});row.add(checkbox,BorderLayout.CENTER);row.add(priceTag,BorderLayout.EAST);
                boolean[] hovered={false};Runnable updateRow=()->{row.setBackground(checkbox.isSelected()?new Color(255,248,225):hovered[0]?new Color(250,251,252):Color.WHITE);row.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(checkbox.isSelected()?YELLOW:hovered[0]?new Color(205,211,218):new Color(228,231,234),1,true),new EmptyBorder(7,11,7,11)));};
                checkbox.addActionListener(e->updateRow.run());row.addMouseListener(new MouseAdapter(){@Override public void mouseEntered(MouseEvent e){hovered[0]=true;updateRow.run();}@Override public void mouseExited(MouseEvent e){hovered[0]=false;updateRow.run();}@Override public void mouseClicked(MouseEvent e){if(e.getSource()==row)checkbox.doClick();}});
                extras.add(row);extras.add(Box.createVerticalStrut(6));
            }
            extras.setPreferredSize(new Dimension(sectionWidth,extras.getPreferredSize().height));options.add(extras);options.add(Box.createVerticalStrut(16));
        }
        JLabel quantityLabel=label("Quantity",14,true,INK);quantityLabel.setAlignmentX(Component.LEFT_ALIGNMENT);quantityLabel.setPreferredSize(new Dimension(sectionWidth,20));quantityLabel.setMaximumSize(new Dimension(sectionWidth,20));options.add(quantityLabel);options.add(Box.createVerticalStrut(7));
        JPanel quantityControl=new JPanel(new BorderLayout(0,0));quantityControl.setOpaque(false);quantityControl.setBorder(new EmptyBorder(2,2,2,2));quantityControl.setPreferredSize(new Dimension(sectionWidth,42));quantityControl.setMinimumSize(new Dimension(sectionWidth,42));quantityControl.setMaximumSize(new Dimension(sectionWidth,42));quantityControl.setAlignmentX(Component.LEFT_ALIGNMENT);JButton minus=new JButton("\u2212"),plus=new JButton("+");JLabel quantityValue=label("1",15,true,INK);
        for(JButton control:List.of(minus,plus)){control.setFont(font(18,true));control.setForeground(INK);control.setBackground(new Color(247,248,250));control.putClientProperty(FlatClientProperties.BUTTON_TYPE,"roundRect");control.setFocusPainted(false);control.setMargin(new Insets(2,8,2,8));control.setPreferredSize(new Dimension(42,38));control.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));}
        quantityValue.setHorizontalAlignment(SwingConstants.CENTER);quantityValue.setPreferredSize(new Dimension(48,38));quantityControl.add(minus,BorderLayout.WEST);quantityControl.add(quantityValue,BorderLayout.CENTER);quantityControl.add(plus,BorderLayout.EAST);quantityControl.setAlignmentX(Component.LEFT_ALIGNMENT);options.add(quantityControl);

        options.setPreferredSize(new Dimension(contentWidth,options.getPreferredSize().height));options.setMaximumSize(new Dimension(contentWidth,Integer.MAX_VALUE));
        JScrollPane scroll=new JScrollPane(options,ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);scroll.setBorder(null);scroll.getViewport().setOpaque(false);scroll.setOpaque(false);scroll.getVerticalScrollBar().setUnitIncrement(16);scroll.getVerticalScrollBar().setPreferredSize(new Dimension(7,0));scroll.getVerticalScrollBar().setUI(new javax.swing.plaf.basic.BasicScrollBarUI(){@Override protected void configureScrollBarColors(){thumbColor=new Color(205,210,216);trackColor=new Color(248,249,250);}@Override protected JButton createDecreaseButton(int orientation){return zeroScrollButton();}@Override protected JButton createIncreaseButton(int orientation){return zeroScrollButton();}private JButton zeroScrollButton(){JButton button=new JButton();button.setPreferredSize(new Dimension(0,0));button.setMinimumSize(new Dimension(0,0));button.setMaximumSize(new Dimension(0,0));return button;}});content.add(scroll,BorderLayout.CENTER);
        JPanel footer=new JPanel();footer.setOpaque(false);footer.setLayout(new BoxLayout(footer,BoxLayout.Y_AXIS));JSeparator divider=new JSeparator();divider.setForeground(new Color(232,234,237));divider.setMaximumSize(new Dimension(Integer.MAX_VALUE,1));footer.add(divider);footer.add(Box.createVerticalStrut(12));JLabel price=label("Total  "+money(item.price),19,true,INK);price.setAlignmentX(Component.LEFT_ALIGNMENT);footer.add(price);footer.add(Box.createVerticalStrut(12));
        JButton add=UiStyles.primary("Add to cart");add.setText("Add to cart");add.setFont(font(15,true));add.setPreferredSize(new Dimension(contentWidth,48));add.setMaximumSize(new Dimension(contentWidth,48));add.setAlignmentX(Component.LEFT_ALIGNMENT);add.putClientProperty(FlatClientProperties.BUTTON_TYPE,"roundRect");add.setBorderPainted(true);add.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));footer.add(add);content.add(footer,BorderLayout.SOUTH);

        Runnable updatePrice=()->{int addOnCount=(int)toppings.stream().filter(JCheckBox::isSelected).count();int quantity=Integer.parseInt(quantityValue.getText());BigDecimal unit=BigDecimal.valueOf(item.price).add(BigDecimal.valueOf(addOnCount*20L));price.setText("Total  "+money(unit.multiply(BigDecimal.valueOf(quantity))));};
        for(JCheckBox topping:toppings)topping.addActionListener(e->updatePrice.run());
        minus.addActionListener(e->{int value=Integer.parseInt(quantityValue.getText());if(value>1){quantityValue.setText(Integer.toString(value-1));updatePrice.run();}});plus.addActionListener(e->{int value=Integer.parseInt(quantityValue.getText());if(value<99){quantityValue.setText(Integer.toString(value+1));updatePrice.run();}});
        add.addActionListener(e->{List<String> chosen=toppings.stream().filter(JCheckBox::isSelected).map(JCheckBox::getText).toList();addToCart(item,Integer.parseInt(quantityValue.getText()),"Regular",0,chosen);d.dispose();});
        d.setContentPane(content);int height=Math.min(760,screen.height-80);d.setSize(width,height);d.setMinimumSize(new Dimension(Math.min(360,width),Math.min(480,height)));d.setLocationRelativeTo(frame);d.setVisible(true);
    }
    private void showCart(){
        JDialog d=new JDialog(frame,true);d.setUndecorated(true);d.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        RoundedPanel content=new RoundedPanel(Color.WHITE,18,new Color(224,227,231),1);content.setLayout(new BorderLayout(0,14));content.setBorder(new EmptyBorder(18,20,18,20));
        JPanel header=new JPanel(new BorderLayout(12,0));header.setOpaque(false);JPanel heading=new JPanel();heading.setOpaque(false);heading.setLayout(new BoxLayout(heading,BoxLayout.Y_AXIS));
        JLabel title=label("Your Cart",23,true,INK);title.setAlignmentX(Component.LEFT_ALIGNMENT);JLabel restaurantLabel=label(cartRestaurant==null?"Choose a restaurant":cartRestaurant.name,14,false,MUTED);restaurantLabel.setAlignmentX(Component.LEFT_ALIGNMENT);heading.add(title);heading.add(Box.createVerticalStrut(4));heading.add(restaurantLabel);header.add(heading,BorderLayout.CENTER);
        JButton close=dialogCloseButton("Close cart",d::dispose);JPanel closeSlot=new JPanel(new GridBagLayout());closeSlot.setOpaque(false);closeSlot.setPreferredSize(new Dimension(30,30));closeSlot.setMinimumSize(new Dimension(30,30));closeSlot.setMaximumSize(new Dimension(30,30));closeSlot.add(close);header.add(closeSlot,BorderLayout.EAST);content.add(header,BorderLayout.NORTH);

        JPanel rows=new ResponsivePanel();rows.setOpaque(false);rows.setLayout(new BoxLayout(rows,BoxLayout.Y_AXIS));
        JScrollPane itemScroll=new JScrollPane(rows,ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);itemScroll.setBorder(null);itemScroll.setOpaque(false);itemScroll.getViewport().setOpaque(false);itemScroll.getVerticalScrollBar().setUnitIncrement(16);itemScroll.setPreferredSize(new Dimension(560,340));
        JButton checkout=UiStyles.primary("Go to Checkout");checkout.setFont(font(15,true));checkout.setPreferredSize(new Dimension(560,50));checkout.setMaximumSize(new Dimension(Integer.MAX_VALUE,50));checkout.setAlignmentX(Component.LEFT_ALIGNMENT);checkout.putClientProperty(FlatClientProperties.BUTTON_TYPE,"roundRect");checkout.setBorderPainted(true);checkout.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));checkout.setEnabled(!cart.isEmpty());JPanel checkoutSlot=new JPanel(new BorderLayout());checkoutSlot.setOpaque(false);checkoutSlot.setPreferredSize(new Dimension(560,50));checkoutSlot.setMaximumSize(new Dimension(Integer.MAX_VALUE,50));checkoutSlot.add(checkout,BorderLayout.CENTER);
        JLabel subtotalAmount=label(money(subtotal()),16,true,INK);JPanel summaryLine=new JPanel(new BorderLayout());summaryLine.setOpaque(false);summaryLine.add(label("Subtotal",15,true,INK),BorderLayout.WEST);summaryLine.add(subtotalAmount,BorderLayout.EAST);
        JPanel footer=new JPanel();footer.setOpaque(false);footer.setLayout(new BoxLayout(footer,BoxLayout.Y_AXIS));JSeparator divider=new JSeparator();divider.setForeground(new Color(232,234,237));divider.setMaximumSize(new Dimension(Integer.MAX_VALUE,1));footer.add(divider);footer.add(Box.createVerticalStrut(12));footer.add(summaryLine);footer.add(Box.createVerticalStrut(12));footer.add(checkoutSlot);content.add(footer,BorderLayout.SOUTH);

        Runnable[] refresh={null};refresh[0]=()->{
            rows.removeAll();
            if(cart.isEmpty()){
                JPanel empty=new JPanel();empty.setOpaque(false);empty.setLayout(new BoxLayout(empty,BoxLayout.Y_AXIS));empty.setAlignmentX(Component.CENTER_ALIGNMENT);empty.setPreferredSize(new Dimension(400,340));empty.setMaximumSize(new Dimension(Integer.MAX_VALUE,340));
                JLabel icon=new JLabel(resourceIcon("cart.png",44,44));icon.setAlignmentX(Component.CENTER_ALIGNMENT);JLabel message=label("Your cart is empty",17,true,INK);message.setAlignmentX(Component.CENTER_ALIGNMENT);JLabel hint=label("Add something delicious to get started.",13,false,MUTED);hint.setAlignmentX(Component.CENTER_ALIGNMENT);JButton browse=UiStyles.secondary("Browse restaurants");browse.setPreferredSize(new Dimension(190,42));browse.setMinimumSize(new Dimension(190,42));browse.setMaximumSize(new Dimension(190,42));browse.setAlignmentX(Component.CENTER_ALIGNMENT);browse.addActionListener(e->{d.dispose();selectRestaurant(selected);});empty.add(Box.createVerticalGlue());empty.add(icon);empty.add(Box.createVerticalStrut(12));empty.add(message);empty.add(Box.createVerticalStrut(5));empty.add(hint);empty.add(Box.createVerticalStrut(16));empty.add(browse);empty.add(Box.createVerticalGlue());rows.add(empty);
            }else for(CartLine line:new ArrayList<>(cart)){
                RoundedPanel row=card(new Color(250,251,252),12);row.setLayout(new BorderLayout(14,0));row.setBorder(new EmptyBorder(13,14,13,14));row.setAlignmentX(Component.LEFT_ALIGNMENT);row.setMaximumSize(new Dimension(Integer.MAX_VALUE,128));
                JPanel details=new JPanel();details.setOpaque(false);details.setLayout(new BoxLayout(details,BoxLayout.Y_AXIS));JTextArea name=new JTextArea(line.item.name);name.setFont(font(15,true));name.setForeground(INK);name.setOpaque(false);name.setEditable(false);name.setFocusable(false);name.setLineWrap(true);name.setWrapStyleWord(true);name.setMargin(new Insets(0,0,0,0));name.setAlignmentX(Component.LEFT_ALIGNMENT);name.setMaximumSize(new Dimension(Integer.MAX_VALUE,66));details.add(name);
                if(!line.customization.isBlank()){JTextArea customization=new JTextArea(line.customization);customization.setFont(font(12,false));customization.setForeground(MUTED);customization.setOpaque(false);customization.setEditable(false);customization.setFocusable(false);customization.setLineWrap(true);customization.setWrapStyleWord(true);customization.setRows(1);customization.setAlignmentX(Component.LEFT_ALIGNMENT);customization.setMaximumSize(new Dimension(Integer.MAX_VALUE,34));details.add(Box.createVerticalStrut(3));details.add(customization);}
                details.add(Box.createVerticalStrut(5));JLabel itemPrice=label(money(line.total()),13,true,INK);itemPrice.setAlignmentX(Component.LEFT_ALIGNMENT);details.add(itemPrice);row.add(details,BorderLayout.CENTER);
                JPanel actions=new JPanel();actions.setOpaque(false);actions.setLayout(new BoxLayout(actions,BoxLayout.Y_AXIS));JPanel stepper=new JPanel(new FlowLayout(FlowLayout.RIGHT,4,0));stepper.setOpaque(false);CartStepButton minus=new CartStepButton("\u2212"),plus=new CartStepButton("+");JLabel count=label(Integer.toString(line.quantity),14,true,INK);count.setHorizontalAlignment(SwingConstants.CENTER);count.setPreferredSize(new Dimension(28,32));minus.setToolTipText("Remove one item");plus.setToolTipText("Add one item");minus.addActionListener(e->{if(line.quantity>1)line.quantity--;else cart.remove(line);refreshCartState();refresh[0].run();});plus.addActionListener(e->{line.quantity++;refreshCartState();refresh[0].run();});stepper.add(minus);stepper.add(count);stepper.add(plus);actions.add(stepper);row.add(actions,BorderLayout.EAST);rows.add(row);rows.add(Box.createVerticalStrut(9));
            }
            subtotalAmount.setText(money(subtotal()));checkout.setEnabled(!cart.isEmpty());rows.revalidate();rows.repaint();
        };
        checkout.addActionListener(e->{d.dispose();showPage("Checkout");});refresh[0].run();
        content.add(itemScroll,BorderLayout.CENTER);d.setContentPane(content);Dimension screen=Toolkit.getDefaultToolkit().getScreenSize();int width=Math.min(620,screen.width-40),height=Math.min(700,screen.height-60);d.setSize(width,height);d.setMinimumSize(new Dimension(Math.min(380,width),Math.min(440,height)));d.setLocationRelativeTo(frame);d.setVisible(true);
    }
    private void placeOrder(){
        if(cart.isEmpty()){JOptionPane.showMessageDialog(frame,"Add an item before placing your order.");return;}
        String name=customerName.getText().trim(),phone=customerPhone.getText().trim();
        long digits=phone.chars().filter(Character::isDigit).count();
        if(name.isBlank()||phone.isBlank()||digits<7){JOptionPane.showMessageDialog(frame,"Enter your name and a valid phone number (at least 7 digits).","Check delivery details",JOptionPane.WARNING_MESSAGE);return;}
        FoodPlace place=cartRestaurant;
        if(place==null||!mapSimulation.restaurantNames().contains(place.name)){JOptionPane.showMessageDialog(frame,"The selected restaurant is unavailable in the delivery map.","Could not place order",JOptionPane.ERROR_MESSAGE);return;}
        if(savedPin==null||savedHomeIndex<0||savedAddress==null||savedAddress.isBlank()){
            if(!editDeliveryPin(place.name)){JOptionPane.showMessageDialog(frame,"Pin your delivery address on the map to place your order.","Delivery address needed",JOptionPane.WARNING_MESSAGE);return;}
        }
        if(savedAddress==null||savedAddress.isBlank()){JOptionPane.showMessageDialog(frame,"Enter your delivery address.","Check delivery details",JOptionPane.WARNING_MESSAGE);return;}
        String pinError=mapSimulation.validateDropoff(savedPin,place.name,true);
        if(pinError!=null){
            JOptionPane.showMessageDialog(frame,"Your saved delivery pin can't be used for this restaurant:\n"+pinError+"\n\nChoose a new pin.","Delivery pin",JOptionPane.WARNING_MESSAGE);
            if(!editDeliveryPin(place.name))return;
            pinError=mapSimulation.validateDropoff(savedPin,place.name,true);
            if(pinError!=null){JOptionPane.showMessageDialog(frame,pinError,"Could not place order",JOptionPane.ERROR_MESSAGE);return;}
        }
        String items=cart.stream().map(x->x.quantity+"x "+x.item.name+(x.customization.isBlank()?"":" ["+x.customization+"]")).reduce((a,b)->a+", "+b).orElse("");
        BigDecimal total=subtotal().add(BigDecimal.valueOf(place.deliveryFee));
        try{
            Location dropoff=savedPin;
            FoodOrder order=mapSimulation.placeOrder(name,place.name,items,dropoff,urgent.isSelected(),true);
            order.setTotal(total.doubleValue());order.setPaymentMethod(payment);order.setDeliveryAddress(savedAddress);order.setCustomerPhone(phone);order.setDeliveryNote(deliveryNote.getText());
            cart.clear();cartRestaurant=null;refreshCartState();showOrderDetails(order);showPage("Orders");refreshOrders();
        }catch(RuntimeException ex){JOptionPane.showMessageDialog(frame,ex.getMessage(),"Could not place order",JOptionPane.ERROR_MESSAGE);}
    }

    private JPanel emptyState(String text,String action,Runnable callback){return emptyState(text,action,callback,null);}
    private JPanel emptyState(String text,String action,Runnable callback,Dimension actionSize){JPanel p=new JPanel();p.setOpaque(false);p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));JLabel message=label(text,16,true,MUTED);message.setAlignmentX(Component.CENTER_ALIGNMENT);p.add(Box.createVerticalStrut(28));p.add(message);JButton b=UiStyles.secondary(action);if(actionSize!=null){b.setPreferredSize(actionSize);b.setMinimumSize(actionSize);b.setMaximumSize(actionSize);}b.setAlignmentX(Component.CENTER_ALIGNMENT);b.addActionListener(e->callback.run());p.add(Box.createVerticalStrut(12));p.add(b);return p;}
    private static JPanel vertical(){JPanel p=new ResponsivePanel();p.setOpaque(false);p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));return p;}
    private static void setImageRenderingQuality(Graphics2D graphics){graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);graphics.setRenderingHint(RenderingHints.KEY_RENDERING,RenderingHints.VALUE_RENDER_QUALITY);}
    private static RoundedPanel card(Color color,int radius){return UiStyles.card(color,radius);}
    private static JPanel scroll(JComponent c){JScrollPane s=new JScrollPane(c);s.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);s.setBorder(null);s.getViewport().setBackground(MAIN);s.getVerticalScrollBar().setUnitIncrement(18);s.putClientProperty("JScrollPane.smoothScrolling",true);JPanel wrap=new JPanel(new BorderLayout());wrap.setOpaque(false);wrap.add(s);return wrap;}
    private static final class ResponsivePanel extends JPanel implements Scrollable{
        ResponsivePanel(){super();}
        ResponsivePanel(LayoutManager layout){super(layout);}
        @Override public Dimension getPreferredScrollableViewportSize(){return getPreferredSize();}
        @Override public int getScrollableUnitIncrement(Rectangle visibleRect,int orientation,int direction){return 18;}
        @Override public int getScrollableBlockIncrement(Rectangle visibleRect,int orientation,int direction){return Math.max(18,(orientation==SwingConstants.VERTICAL?visibleRect.height:visibleRect.width)-18);}
        @Override public boolean getScrollableTracksViewportWidth(){return true;}
        @Override public boolean getScrollableTracksViewportHeight(){return false;}
    }
    private static final class CheckoutColumns extends JPanel implements Scrollable{
        CheckoutColumns(){super();}
        @Override public Dimension getPreferredScrollableViewportSize(){return getPreferredSize();}
        @Override public int getScrollableUnitIncrement(Rectangle visibleRect,int orientation,int direction){return 18;}
        @Override public int getScrollableBlockIncrement(Rectangle visibleRect,int orientation,int direction){return Math.max(18,(orientation==SwingConstants.VERTICAL?visibleRect.height:visibleRect.width)-18);}
        @Override public boolean getScrollableTracksViewportWidth(){return true;}
        @Override public boolean getScrollableTracksViewportHeight(){return getParent() instanceof JViewport viewport&&getPreferredSize().height<=viewport.getExtentSize().height;}
    }
    private static JLabel label(String text,int size,boolean bold,Color color){JLabel l=new JLabel(text);l.setFont(font(size,bold));l.setForeground(color);return l;}
    private static Font font(int size,boolean bold){return new Font("Poppins",bold?Font.BOLD:Font.PLAIN,size);}
    private static String money(double amount){return money(BigDecimal.valueOf(amount));}
    private static String money(BigDecimal amount){NumberFormat f=NumberFormat.getNumberInstance(Locale.US);f.setMinimumFractionDigits(2);f.setMaximumFractionDigits(2);return "PHP "+f.format(amount);}
    private BigDecimal subtotal(){return cart.stream().map(CartLine::total).reduce(BigDecimal.ZERO,BigDecimal::add);}
    private static MouseAdapter click(Consumer<MouseEvent> action){return new MouseAdapter(){@Override public void mouseClicked(MouseEvent e){action.accept(e);}};}
    private static DocumentListener doc(Runnable r){return new DocumentListener(){@Override public void insertUpdate(DocumentEvent e){r.run();}@Override public void removeUpdate(DocumentEvent e){r.run();}@Override public void changedUpdate(DocumentEvent e){r.run();}};}

    private static final class SearchField extends JPanel{
        private final JTextField field;
        SearchField(String placeholder){
            super(new BorderLayout(5,0));field=UiStyles.searchField(placeholder);setOpaque(false);setBorder(new EmptyBorder(3,24,3,18));
            field.setBorder(null);field.setOpaque(false);field.setPreferredSize(new Dimension(230,26));add(field,BorderLayout.CENTER);
            Icon icon=Resources.icon("/icons/search.png",12,12);
            if(icon==null)icon=UiStyles.searchIcon();
            add(new JLabel(icon),BorderLayout.EAST);
        }
        @Override protected void paintComponent(Graphics graphics){super.paintComponent(graphics);Graphics2D g=(Graphics2D)graphics.create();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.setColor(Color.WHITE);g.fill(new RoundRectangle2D.Float(0,0,getWidth()-1,getHeight()-1,getHeight(),getHeight()));g.dispose();}
        String getText(){return field.getText();}void setText(String text){field.setText(text);}void addDocumentListener(DocumentListener listener){field.getDocument().addDocumentListener(listener);}void addActionListener(ActionListener listener){field.addActionListener(listener);}
    }
    private static final class BannerComposition extends JPanel{
        private final FoodArt art;private final BrandBadge badge;
        BannerComposition(FoodPlace place){setLayout(null);setOpaque(false);setPreferredSize(new Dimension(480,200));art=new FoodArt(place.name,place.cuisine,480,170,14,false,place.cover);badge=new BrandBadge(place.name);add(art);add(badge);}
        @Override public void doLayout(){art.setBounds(0,0,getWidth(),172);int size=74;badge.setBounds(getWidth()-size-8,126,size,size);setComponentZOrder(badge,0);setComponentZOrder(art,1);}
    }
    private static final class BrandBadge extends JComponent{
        private static final Map<String,BufferedImage> LOGOS=new HashMap<>();
        private String name;BrandBadge(String name){this.name=name;setOpaque(false);}
        void setRestaurant(String name){this.name=name;repaint();}
        private BufferedImage logo(){return LOGOS.computeIfAbsent(name,key->{String path=switch(key){case "Jollibee"->"/images/restaurants/logos/jollibee-icon.jpg";case "McDonald's"->"/images/restaurants/logos/mcdonalds-icon.png";case "Mang Inasal"->"/images/restaurants/logos/mang-inasal-icon.png";default->null;};if(path==null)return null;try(InputStream in=Resources.open(path)){return in==null?null:ImageIO.read(in);}catch(Exception ex){return null;}});}
        @Override protected void paintComponent(Graphics graphics){Graphics2D g=(Graphics2D)graphics.create();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);setImageRenderingQuality(g);int d=Math.min(getWidth(),getHeight())-4;g.setColor(new Color(0,0,0,24));g.fillOval(3,4,d,d);g.setColor(Color.WHITE);g.fillOval(1,1,d,d);BufferedImage logo=logo();if(logo!=null){g.clip(new Ellipse2D.Float(1,1,d,d));g.drawImage(logo,1,1,d,d,null);}g.setClip(null);g.setColor(new Color(238,238,238));g.drawOval(1,1,d,d);g.dispose();}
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
    private static final class CartStepButton extends JButton{
        CartStepButton(String text){super(text);setFont(font(16,true));setForeground(INK);setContentAreaFilled(false);setOpaque(false);setBorderPainted(false);setFocusPainted(false);setRolloverEnabled(true);setPreferredSize(new Dimension(30,30));setMinimumSize(new Dimension(30,30));setMaximumSize(new Dimension(30,30));setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));}
        @Override protected void paintComponent(Graphics graphics){Graphics2D g=(Graphics2D)graphics.create();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);ButtonModel buttonModel=getModel();int diameter=Math.min(getWidth(),getHeight())-2;int x=(getWidth()-diameter)/2,y=(getHeight()-diameter)/2;g.setColor(buttonModel.isPressed()?new Color(232,235,238):buttonModel.isRollover()?new Color(240,242,244):new Color(248,249,250));g.fillOval(x,y,diameter,diameter);g.setColor(isFocusOwner()?GREEN:new Color(220,224,228));g.setStroke(new BasicStroke(isFocusOwner()?1.5f:1f));g.drawOval(x,y,diameter-1,diameter-1);g.setColor(INK);g.setFont(getFont());FontMetrics metrics=g.getFontMetrics();g.drawString(getText(),(getWidth()-metrics.stringWidth(getText()))/2,(getHeight()-metrics.getHeight())/2+metrics.getAscent());g.dispose();}
    }
    private static final class ChoiceCheckIcon implements Icon{
        private final boolean selected;ChoiceCheckIcon(boolean selected){this.selected=selected;}
        @Override public int getIconWidth(){return 17;}@Override public int getIconHeight(){return 17;}
        @Override public void paintIcon(Component component,Graphics graphics,int x,int y){Graphics2D g=(Graphics2D)graphics.create();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.setColor(selected?YELLOW:new Color(255,255,255));g.fillRoundRect(x+1,y+1,15,15,5,5);g.setColor(selected?new Color(223,164,35):new Color(190,196,202));g.setStroke(new BasicStroke(1.2f));g.drawRoundRect(x+1,y+1,14,14,5,5);if(selected){g.setColor(INK);g.setStroke(new BasicStroke(1.8f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.drawLine(x+4,y+8,x+7,y+11);g.drawLine(x+7,y+11,x+12,y+5);}g.dispose();}
    }
    private static final class ProductImage extends JComponent{
        private final BufferedImage image;
        ProductImage(String path){BufferedImage loaded=null;try(InputStream input=Resources.open(path)){if(input!=null)loaded=ImageIO.read(input);}catch(Exception ignored){}image=trimLightMargins(loaded);setOpaque(false);}
        private static BufferedImage trimLightMargins(BufferedImage source){
            if(source==null)return null;int left=source.getWidth(),top=source.getHeight(),right=-1,bottom=-1;
            for(int y=0;y<source.getHeight();y++)for(int x=0;x<source.getWidth();x++){
                int pixel=source.getRGB(x,y),alpha=(pixel>>>24)&0xff,red=(pixel>>>16)&0xff,green=(pixel>>>8)&0xff,blue=pixel&0xff;
                if(alpha>24&&(Math.min(red,Math.min(green,blue))<238||Math.max(red,Math.max(green,blue))-Math.min(red,Math.min(green,blue))>18)){left=Math.min(left,x);top=Math.min(top,y);right=Math.max(right,x);bottom=Math.max(bottom,y);}
            }
            if(right<left||bottom<top)return source;int padding=4;left=Math.max(0,left-padding);top=Math.max(0,top-padding);right=Math.min(source.getWidth()-1,right+padding);bottom=Math.min(source.getHeight()-1,bottom+padding);
            BufferedImage cropped=new BufferedImage(right-left+1,bottom-top+1,BufferedImage.TYPE_INT_ARGB);Graphics2D g=cropped.createGraphics();g.drawImage(source,0,0,cropped.getWidth(),cropped.getHeight(),left,top,right+1,bottom+1,null);g.dispose();return cropped;
        }
        @Override protected void paintComponent(Graphics graphics){super.paintComponent(graphics);Graphics2D g=(Graphics2D)graphics.create();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);setImageRenderingQuality(g);Shape clip=new RoundRectangle2D.Float(0,0,getWidth(),getHeight(),18,18);g.setColor(Color.WHITE);g.fill(clip);g.clip(clip);if(image!=null){double scale=Math.min((double)getWidth()/image.getWidth(),(double)getHeight()/image.getHeight());int width=(int)Math.round(image.getWidth()*scale),height=(int)Math.round(image.getHeight()*scale);g.drawImage(image,(getWidth()-width)/2,(getHeight()-height)/2,width,height,null);}g.dispose();}
    }
    private static final class FoodArt extends JComponent{private static final Map<String,BufferedImage> IMAGES=new HashMap<>();private final String name,category,path;private final boolean circle;private Color imageBackground;FoodArt(String n,String c,int w,int h,int radius,boolean circle,String path){name=n;category=c;this.path=path;this.circle=circle;setPreferredSize(new Dimension(w,h));setMinimumSize(new Dimension(w,h));setOpaque(false);}void setImageBackground(Color color){imageBackground=color;repaint();}private BufferedImage image(){if(path==null)return null;return IMAGES.computeIfAbsent(path,p->{try(InputStream in=Resources.open(p)){return in==null?null:ImageIO.read(in);}catch(Exception ex){return null;}});}@Override protected void paintComponent(Graphics graphics){super.paintComponent(graphics);Graphics2D g=(Graphics2D)graphics.create();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);setImageRenderingQuality(g);Shape shape=circle?new Ellipse2D.Float(0,0,getWidth(),getHeight()):new RoundRectangle2D.Float(0,0,getWidth(),getHeight(),18,18);g.clip(shape);if(imageBackground!=null){g.setColor(imageBackground);g.fill(shape);}BufferedImage image=image();if(image!=null){double scale=Math.max((double)getWidth()/image.getWidth(),(double)getHeight()/image.getHeight());int w=(int)(image.getWidth()*scale),h=(int)(image.getHeight()*scale);g.drawImage(image,(getWidth()-w)/2,(getHeight()-h)/2,w,h,null);}else{int seed=Objects.hash(name,category);Color a=Color.getHSBColor((seed&0xffff)/65535f,.30f,.96f),b=Color.getHSBColor(((seed>>>8)&0xffff)/65535f,.48f,.82f);g.setPaint(new GradientPaint(0,0,a,getWidth(),getHeight(),b));g.fill(shape);g.setColor(new Color(255,255,255,130));int m=Math.min(getWidth(),getHeight());g.fillOval(getWidth()/2-m/4,getHeight()/2-m/4,m/2,m/2);g.setColor(new Color(255,255,255,200));g.setStroke(new BasicStroke(Math.max(2,m*.025f)));g.drawOval(getWidth()/2-m/5,getHeight()/2-m/5,2*m/5,2*m/5);g.setColor(INK);g.setFont(getFont().deriveFont(Font.BOLD,Math.max(12,m*.20f)));String s=name==null||name.isBlank()?"Food":name.substring(0,1).toUpperCase(Locale.ROOT);FontMetrics fm=g.getFontMetrics();g.drawString(s,(getWidth()-fm.stringWidth(s))/2,getHeight()/2+fm.getAscent()/3);if(!circle&&getWidth()>140){g.setFont(getFont().deriveFont(Font.PLAIN,12f));g.drawString(category==null?"":category,14,getHeight()-12);}}g.dispose();}}
    private static final class FoodPlace{final String name,cuisine,branch,cover,eta;final double rating,deliveryFee;final List<FoodItem> items;FoodPlace(String n,String c,String b,String cover,double rating,String eta,double fee,List<FoodItem> i){name=n;cuisine=c;branch=b;this.cover=cover;this.rating=rating;this.eta=eta;deliveryFee=fee;items=List.copyOf(i);}}
    private static final class FoodItem{final String name,description,category,image;final double price;FoodItem(String n,String d,String c,double p,String image){name=n;description=d;category=c;price=p;this.image=image;}}
    private static final class CartLine{final String productKey;final FoodItem item;final String customization;final BigDecimal unitPrice;int quantity;CartLine(String key,FoodItem item,int quantity,String customization,BigDecimal unitPrice){if(quantity<=0)throw new IllegalArgumentException("Cart quantity must be positive");productKey=key;this.item=item;this.quantity=quantity;this.customization=customization;this.unitPrice=unitPrice;}BigDecimal total(){return unitPrice.multiply(BigDecimal.valueOf(quantity));}}
    private static final class Demo {
        static List<FoodPlace> menu() {
            Map<String, List<FoodItem>> itemsByRestaurant = new LinkedHashMap<>();
            for (String name : List.of("Jollibee", "McDonald's", "Mang Inasal")) {
                itemsByRestaurant.put(name, new ArrayList<>());
            }
            try (InputStream stream = Resources.open("/data/menu-catalog.tsv")) {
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
                            "/images/restaurants/banners/jollibee-banner.jpg", 4.8, "20-30 min", 49,
                            itemsByRestaurant.get("Jollibee")),
                    new FoodPlace("McDonald's", "American Fast Food", "McDonald's Quezon City",
                            "/images/restaurants/banners/mcdonalds-banner.jpg", 4.7, "15-25 min", 49,
                            itemsByRestaurant.get("McDonald's")),
                    new FoodPlace("Mang Inasal", "Filipino Inasal", "Mang Inasal Pasig City",
                            "/images/restaurants/banners/mang-inasal-banner.jpg",
                            4.6, "25-35 min", 59, itemsByRestaurant.get("Mang Inasal")));
        }
    }

}
