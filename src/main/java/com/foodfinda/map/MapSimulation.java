package com.foodfinda.map;

import com.foodfinda.algorithms.OrderPriority;
import com.foodfinda.models.*;
import java.time.LocalDateTime;
import java.util.*;

public final class MapSimulation {
    private final GridMap grid=new GridMap(); private final DijkstraRouter router=new DijkstraRouter(); private final PlacementValidator validator=new PlacementValidator();
    private final List<Restaurant> restaurants=new ArrayList<>(); private final List<RiderAgent> riders=new ArrayList<>(); private final List<FoodOrder> orders=new ArrayList<>();
    private final Map<Integer,FoodOrder> byId=new HashMap<>(); private final PriorityQueue<FoodOrder> pending=new PriorityQueue<>(OrderPriority.comparator());
    private final ArrayDeque<String> events=new ArrayDeque<>(); private final List<Runnable> listeners=new ArrayList<>();
    private final List<Location> dropoffs=new ArrayList<>(DemoMapLayout.DROPOFFS);
    private int tickCount,nextId=1001;
    public MapSimulation(){validator.validateDemoLayout(grid,router);for(int i=0;i<3;i++)restaurants.add(new Restaurant(DemoMapLayout.RESTAURANT_NAMES.get(i),DemoMapLayout.RESTAURANTS.get(i)));for(int i=0;i<4;i++)riders.add(new RiderAgent(new Rider(DemoMapLayout.RIDER_NAMES.get(i),DemoMapLayout.RIDERS.get(i))));seed();}
    public GridMap grid(){return grid;} public List<RiderAgent> riders(){return List.copyOf(riders);} public List<FoodOrder> orders(){return List.copyOf(orders);} public List<String> restaurantNames(){return restaurants.stream().map(Restaurant::name).toList();} public List<Restaurant> restaurants(){return List.copyOf(restaurants);} public List<Location> dropoffs(){return List.copyOf(dropoffs);}
    public String moveAnchor(String type,int index,Location destination){
        Objects.requireNonNull(destination,"destination");
        if(!grid.inBounds(destination)||!grid.walkable(destination))return "Choose an open road node.";
        if(type==null)return "Choose a restaurant, rider, or home marker.";
        if(type.equals("home")&&(index<0||index>=dropoffs.size())||type.equals("restaurant")&&(index<0||index>=restaurants.size())||type.equals("rider")&&(index<0||index>=riders.size())||!type.equals("home")&&!type.equals("restaurant")&&!type.equals("rider"))return "That map marker cannot be moved.";
        List<Location> occupied=new ArrayList<>(); restaurants.forEach(r->occupied.add(r.location())); riders.forEach(r->occupied.add(r.location())); occupied.addAll(dropoffs); occupied.addAll(activeDropoffs());
        Location origin;
        if(type.equals("home")){origin=dropoffs.get(index);}
        else if(type.equals("restaurant")){if(orders.stream().anyMatch(o->o.getRestaurant().name().equals(restaurants.get(index).name())&&o.getStatus()!=OrderStatus.DELIVERED&&o.getStatus()!=OrderStatus.CANCELLED))return "This restaurant has an active order.";origin=restaurants.get(index).location();}
        else {RiderAgent rider=riders.get(index);if(rider.phase()!=RiderAgent.Phase.IDLE)return "A rider with an active delivery cannot be moved.";origin=rider.location();}
        if(origin.equals(destination))return null;
        if(occupied.contains(destination))return "That node is already occupied.";
        if(type.equals("home")){dropoffs.set(index,destination);}
        else if(type.equals("restaurant")){Restaurant old=restaurants.get(index);restaurants.set(index,new Restaurant(old.id(),old.name(),old.category(),old.address(),old.available(),old.rating(),destination));}
        else {RiderAgent rider=riders.get(index);rider.rider().setLocation(destination);rider.previousLocation=destination;}
        notifyListeners();return null;
    }
    public List<Location> activeDropoffs(){return orders.stream().filter(o->o.getStatus()!=OrderStatus.DELIVERED&&o.getStatus()!=OrderStatus.CANCELLED).map(FoodOrder::getDeliveryLocation).toList();}
    public int tickCount(){return tickCount;} public List<String> recentEvents(){return List.copyOf(events);} public void addChangeListener(Runnable l){listeners.add(l);}
    public Optional<FoodOrder> order(int id){return Optional.ofNullable(byId.get(id));} public Optional<String> statusOf(int id){return order(id).map(o->o.getStatus().name());}
    public String validateDropoff(Location p,String restaurant){return validateDropoff(p,restaurant,false);} public String validateDropoff(Location p,String restaurant,boolean allowSharedDropoff){Restaurant selected=findRestaurant(restaurant);String error=validator.validateDropoff(p,grid,restaurants.stream().map(Restaurant::location).toList(),riderLocations(),activeDropoffs(),allowSharedDropoff);if(error!=null)return error;if(!router.route(grid,selected.location(),p).reachable())return "That cell cannot be reached from "+selected.name()+".";return null;}
    public Location nextValidDropoff(String name){Restaurant r=findRestaurant(name);for(int y=0;y<GridMap.ROWS;y++)for(int x=0;x<GridMap.COLS;x++){Location p=new Location(x,y);if(validator.validateDropoff(p,grid,restaurants.stream().map(Restaurant::location).toList(),riderLocations(),activeDropoffs())==null&&router.route(grid,r.location(),p).reachable())return p;}throw new IllegalStateException("No valid reachable drop-off cells remain.");}
    public FoodOrder placeOrder(String name,String item,Location dropoff,boolean urgent){return placeOrder("Customer",name,item,dropoff,urgent);}
    public FoodOrder placeOrder(String customer,String name,String item,Location dropoff,boolean urgent){return placeOrder(customer,name,item,dropoff,urgent,false);}
    public FoodOrder placeOrder(String customer,String name,String item,Location dropoff,boolean urgent,boolean allowSharedDropoff){Restaurant restaurant=findRestaurant(name);String error=validator.validateDropoff(dropoff,grid,restaurants.stream().map(Restaurant::location).toList(),riderLocations(),activeDropoffs(),allowSharedDropoff);if(error!=null)throw new IllegalArgumentException(error);if(!router.route(grid,restaurant.location(),dropoff).reachable())throw new IllegalArgumentException("That cell cannot be reached from "+name+".");FoodOrder o=create(customer,restaurant,item,dropoff,urgent);pending.add(o);dispatch();notifyListeners();return o;}
    private FoodOrder create(String customer,Restaurant r,String item,Location d,boolean urgent){int id=nextId++;FoodOrder o=new FoodOrder(id,customer,r,d,item,urgent,LocalDateTime.now());if(id==1001){o.setTotal(149);o.setPaymentMethod("Cash on delivery");o.setDeliveryAddress("Demo address");}orders.add(o);byId.put(id,o);return o;}
    private Restaurant findRestaurant(String name){return restaurants.stream().filter(r->r.name().equals(name)).findFirst().orElseThrow(()->new IllegalArgumentException("Unknown restaurant: "+name));}
    private List<Location> riderLocations(){return riders.stream().map(RiderAgent::location).toList();}
    private void seed(){FoodOrder demo=create("Demo customer",findRestaurant("Jollibee"),"1-pc Chickenjoy Solo",new Location(5,12),true);pending.add(demo);dispatch();}
    private void dispatch(){while(!pending.isEmpty()){FoodOrder o=pending.peek();RiderAgent chosen=null;int best=Integer.MAX_VALUE;for(RiderAgent r:riders)if(r.available){int cost=router.route(grid,r.location(),o.getRestaurant().location()).totalCost();if(cost<best||(cost==best&&(chosen==null||r.rider().getName().compareTo(chosen.rider().getName())<0))){best=cost;chosen=r;}}if(chosen==null)return;pending.remove();chosen.available=false;chosen.rider().setAvailable(false);chosen.currentOrder=o;o.setRider(chosen.rider());o.setStatus(OrderStatus.CONFIRMED);DijkstraRouter.Route route=router.route(grid,chosen.location(),o.getRestaurant().location());chosen.path=route.cells();chosen.pathIndex=1;chosen.phase=chosen.location().equals(o.getRestaurant().location())?RiderAgent.Phase.WAITING_PICKUP:RiderAgent.Phase.TO_RESTAURANT;log(chosen.rider().getName()+" confirmed order #"+o.getId());}}
    public boolean cancelOrder(int id){FoodOrder o=byId.get(id);if(o==null||o.getStatus()==OrderStatus.OUT_FOR_DELIVERY||o.getStatus()==OrderStatus.DELIVERED||o.getStatus()==OrderStatus.CANCELLED)return false;pending.remove(o);for(RiderAgent r:riders)if(r.currentOrder==o){r.available=true;r.rider().setAvailable(true);r.currentOrder=null;r.phase=RiderAgent.Phase.IDLE;r.path=List.of();r.pathIndex=0;}o.setStatus(OrderStatus.CANCELLED);log("Order #"+id+" cancelled");dispatch();notifyListeners();return true;}
    public void step(){tickCount++;List<RiderAgent> stable=riders.stream().sorted(Comparator.comparing(r->r.rider().getName())).toList();for(RiderAgent r:stable)if(r.phase==RiderAgent.Phase.WAITING_PICKUP){FoodOrder o=r.currentOrder;o.setStatus(OrderStatus.OUT_FOR_DELIVERY);r.phase=RiderAgent.Phase.TO_CUSTOMER;r.path=router.route(grid,o.getRestaurant().location(),o.getDeliveryLocation()).cells();r.pathIndex=1;log(r.rider().getName()+" picked up order #"+o.getId());}
        for(RiderAgent r:stable)if(r.phase==RiderAgent.Phase.TO_RESTAURANT||r.phase==RiderAgent.Phase.TO_CUSTOMER){if(r.pathIndex<r.path.size()){r.previousLocation=r.location();r.rider().setLocation(r.path.get(r.pathIndex++));r.moveStartedNanos=System.nanoTime();if(r.phase==RiderAgent.Phase.TO_RESTAURANT&&r.location().equals(r.currentOrder.getRestaurant().location())){r.phase=RiderAgent.Phase.WAITING_PICKUP;log(r.rider().getName()+" arrived at "+r.currentOrder.getRestaurant().name());}else if(r.phase==RiderAgent.Phase.TO_CUSTOMER&&r.location().equals(r.currentOrder.getDeliveryLocation()))complete(r);}}
        dispatch();notifyListeners();}
    private void complete(RiderAgent r){FoodOrder o=r.currentOrder;o.setStatus(OrderStatus.DELIVERED);log(r.rider().getName()+" delivered order #"+o.getId());r.available=true;r.rider().setAvailable(true);r.phase=RiderAgent.Phase.IDLE;r.currentOrder=null;r.path=List.of();r.pathIndex=0;}
    public void reset(){tickCount=0;nextId=1001;orders.clear();byId.clear();pending.clear();events.clear();for(int i=0;i<riders.size();i++){RiderAgent r=riders.get(i);r.rider().setLocation(DemoMapLayout.RIDERS.get(i));r.rider().setAvailable(true);r.available=true;r.phase=RiderAgent.Phase.IDLE;r.currentOrder=null;r.path=List.of();r.pathIndex=0;r.previousLocation=r.location();r.moveStartedNanos=0;}seed();notifyListeners();}
    private void log(String e){events.addFirst(e);while(events.size()>50)events.removeLast();} private void notifyListeners(){for(Runnable l:List.copyOf(listeners))l.run();}
}
