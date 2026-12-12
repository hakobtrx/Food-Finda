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
    private record Stop(Location at,FoodOrder order,boolean pickup){ }
    public MapSimulation(){validator.validateDemoLayout(grid,router);for(int i=0;i<3;i++)restaurants.add(new Restaurant(DemoMapLayout.RESTAURANT_NAMES.get(i),DemoMapLayout.RESTAURANTS.get(i)));for(int i=0;i<4;i++){RiderAgent r=new RiderAgent(new Rider(DemoMapLayout.RIDER_NAMES.get(i),DemoMapLayout.RIDERS.get(i)));r.station=DemoMapLayout.HUB_STAGING.get(i);riders.add(r);}}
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
        else {RiderAgent rider=riders.get(index);rider.rider().setLocation(destination);rider.previousLocation=destination;rider.station=destination;}
        notifyListeners();return null;
    }
    public List<Location> activeDropoffs(){return orders.stream().filter(o->o.getStatus()!=OrderStatus.DELIVERED&&o.getStatus()!=OrderStatus.CANCELLED).map(FoodOrder::getDeliveryLocation).toList();}
    public int tickCount(){return tickCount;} public List<String> recentEvents(){return List.copyOf(events);} public void addChangeListener(Runnable l){listeners.add(l);}
    public Optional<FoodOrder> order(int id){return Optional.ofNullable(byId.get(id));} public Optional<String> statusOf(int id){return order(id).map(o->o.getStatus().name());}
    public String validateDropoff(Location p,String restaurant){return validateDropoff(p,restaurant,false);}
    public String validateDropoff(Location p,String restaurant,boolean allowSharedDropoff){Restaurant selected=findRestaurant(restaurant);List<Location> riderSpots=dropoffs.contains(p)?List.of():riderLocations();String error=validator.validateDropoff(p,grid,restaurants.stream().map(Restaurant::location).toList(),riderSpots,activeDropoffs(),allowSharedDropoff);if(error!=null)return error;if(!router.route(grid,selected.location(),p).reachable())return "That cell cannot be reached from "+selected.name()+".";return null;}
    public Location nextValidDropoff(String name){Restaurant r=findRestaurant(name);for(int y=0;y<GridMap.ROWS;y++)for(int x=0;x<GridMap.COLS;x++){Location p=new Location(x,y);String error=validator.validateDropoff(p,grid,restaurants.stream().map(Restaurant::location).toList(),riderLocations(),activeDropoffs());if(error==null&&router.route(grid,r.location(),p).reachable())return p;}throw new IllegalStateException("No valid reachable drop-off cells remain.");}
    public FoodOrder placeOrder(String name,String item,Location dropoff,boolean urgent){return placeOrder("Customer",name,item,dropoff,urgent);}
    public FoodOrder placeOrder(String customer,String name,String item,Location dropoff,boolean urgent){return placeOrder(customer,name,item,dropoff,urgent,false);}
    public FoodOrder placeOrder(String customer,String name,String item,Location dropoff,boolean urgent,boolean allowSharedDropoff){Restaurant restaurant=findRestaurant(name);String error=validator.validateDropoff(dropoff,grid,restaurants.stream().map(Restaurant::location).toList(),riderLocations(),activeDropoffs(),allowSharedDropoff);if(error!=null)throw new IllegalArgumentException(error);if(!router.route(grid,restaurant.location(),dropoff).reachable())throw new IllegalArgumentException("That cell cannot be reached from "+name+".");FoodOrder o=create(customer,restaurant,item,dropoff,urgent);pending.add(o);dispatch();notifyListeners();return o;}
    private FoodOrder create(String customer,Restaurant r,String item,Location d,boolean urgent){int id=nextId++;FoodOrder o=new FoodOrder(id,customer,r,d,item,urgent,LocalDateTime.now());orders.add(o);byId.put(id,o);return o;}
    private Restaurant findRestaurant(String name){return restaurants.stream().filter(r->r.name().equals(name)).findFirst().orElseThrow(()->new IllegalArgumentException("Unknown restaurant: "+name));}
    private List<Location> riderLocations(){return riders.stream().map(RiderAgent::location).toList();}
    private void dispatch(){
        while(!pending.isEmpty()){
            FoodOrder o=pending.peek();
            RiderAgent chosen=chooseRider(o);
            if(chosen==null){
                if(!o.isUrgent()||!preempt(o))return;
                continue;
            }
            pending.remove();
            assign(chosen,o);
        }
    }
    /** Idle riders are preferred; busy riders only get a second order when no idle rider exists. Returning riders count as idle. */
    private RiderAgent chooseRider(FoodOrder o){
        RiderAgent best=null;int bestCost=Integer.MAX_VALUE;boolean idleFound=false;
        for(RiderAgent r:riders)if(r.load.isEmpty()&&(r.phase==RiderAgent.Phase.IDLE||r.phase==RiderAgent.Phase.RETURNING)){
            idleFound=true;
            int cost=router.route(grid,r.location(),o.getRestaurant().location()).totalCost();
            if(cost<bestCost||(cost==bestCost&&(best==null||r.rider().getName().compareTo(best.rider().getName())<0))){bestCost=cost;best=r;}
        }
        if(idleFound)return best;
        int bestIncrease=Integer.MAX_VALUE;
        for(RiderAgent r:riders){
            if(!r.hasCapacity())continue;
            List<FoodOrder> trial=new ArrayList<>(r.load);trial.add(o);trial.sort(OrderPriority.comparator());
            int increase=planCost(r,trial)-planCost(r,r.load);
            if(increase<bestIncrease||(increase==bestIncrease&&(best==null||r.rider().getName().compareTo(best.rider().getName())<0))){bestIncrease=increase;best=r;}
        }
        return best;
    }
    private void assign(RiderAgent r,FoodOrder o){
        r.load.add(o);
        r.load.sort(OrderPriority.comparator());
        o.setRider(r.rider());
        o.setStatus(OrderStatus.CONFIRMED);
        retarget(r);
        log(r.rider().getName()+" confirmed order #"+o.getId());
    }
    /** Frees the newest un-picked non-urgent order when an urgent order has no free rider slot. */
    private boolean preempt(FoodOrder urgent){
        RiderAgent rider=null;FoodOrder bump=null;
        for(RiderAgent r:riders)for(FoodOrder o:r.load){
            if(o.isUrgent()||o.getStatus()==OrderStatus.OUT_FOR_DELIVERY)continue;
            if(bump==null||newer(o,bump)){bump=o;rider=r;}
        }
        if(bump==null){log("Urgent order #"+urgent.getId()+" is waiting for a rider slot");return false;}
        rider.load.remove(bump);
        bump.setRider(null);
        bump.setStatus(OrderStatus.PLACED);
        pending.add(bump);
        retarget(rider);
        log(rider.rider().getName()+" released order #"+bump.getId()+" for urgent order #"+urgent.getId());
        return true;
    }
    private boolean newer(FoodOrder a,FoodOrder b){int c=a.getPlacedAt().compareTo(b.getPlacedAt());return c>0||(c==0&&a.getId()>b.getId());}
    private List<Stop> plan(List<FoodOrder> load){
        ArrayList<Stop> stops=new ArrayList<>();
        for(FoodOrder o:load){
            if(o.getStatus()==OrderStatus.OUT_FOR_DELIVERY||o.getStatus()==OrderStatus.DELIVERED||o.getStatus()==OrderStatus.CANCELLED)continue;
            boolean seen=false;
            for(Stop s:stops)if(s.pickup()&&s.at().equals(o.getRestaurant().location())){seen=true;break;}
            if(!seen)stops.add(new Stop(o.getRestaurant().location(),o,true));
        }
        for(FoodOrder o:load){
            if(o.getStatus()==OrderStatus.DELIVERED||o.getStatus()==OrderStatus.CANCELLED)continue;
            stops.add(new Stop(o.getDeliveryLocation(),o,false));
        }
        return stops;
    }
    private int planCost(RiderAgent r,List<FoodOrder> load){
        int total=0;Location from=r.location();
        for(Stop s:plan(load)){total+=router.route(grid,from,s.at()).totalCost();from=s.at();}
        return total;
    }
    private void retarget(RiderAgent r){
        List<Stop> stops=plan(r.load);
        if(stops.isEmpty()){returnToHub(r);return;}
        Stop next=stops.get(0);
        r.target=next.at();
        r.targetPickup=next.pickup();
        r.phase=next.pickup()?RiderAgent.Phase.TO_RESTAURANT:RiderAgent.Phase.TO_CUSTOMER;
        r.path=router.route(grid,r.location(),next.at()).cells();
        r.pathIndex=r.path.size()>1?1:0;
        r.available=false;
        r.rider().setAvailable(false);
    }
    private void idle(RiderAgent r){
        r.phase=RiderAgent.Phase.IDLE;r.load.clear();r.target=null;r.targetPickup=false;
        r.path=List.of();r.pathIndex=0;r.available=true;r.rider().setAvailable(true);
    }
    /** Send an empty rider back to its dispatch-hub staging bay. */
    private void returnToHub(RiderAgent r){
        Location station=r.station;
        if(r.location().equals(station)){idle(r);return;}
        r.target=station;
        r.targetPickup=false;
        r.phase=RiderAgent.Phase.RETURNING;
        r.path=router.route(grid,r.location(),station).cells();
        r.pathIndex=r.path.size()>1?1:0;
        r.available=true;
        r.rider().setAvailable(true);
    }
    private void arrive(RiderAgent r){
        if(r.targetPickup){
            for(FoodOrder o:List.copyOf(r.load))
                if(o.getStatus()!=OrderStatus.OUT_FOR_DELIVERY&&o.getRestaurant().location().equals(r.target)){
                    o.setStatus(OrderStatus.OUT_FOR_DELIVERY);
                    log(r.rider().getName()+" picked up order #"+o.getId());
                }
        }else{
            for(FoodOrder o:List.copyOf(r.load))
                if(o.getStatus()!=OrderStatus.DELIVERED&&o.getDeliveryLocation().equals(r.target)){
                    o.setStatus(OrderStatus.DELIVERED);
                    r.load.remove(o);
                    log(r.rider().getName()+" delivered order #"+o.getId());
                }
        }
        retarget(r);
    }
    /** Flattened remaining route for a rider, used by the map overlay. */
    public List<Location> remainingRoute(RiderAgent rider){
        ArrayList<Location> cells=new ArrayList<>();
        Location from=rider.location();
        for(Stop s:plan(rider.load)){
            List<Location> leg=router.route(grid,from,s.at()).cells();
            for(int i=cells.isEmpty()?0:1;i<leg.size();i++)cells.add(leg.get(i));
            from=s.at();
        }
        return cells;
    }
    /** Remaining path cost for one order, counting every stop before its drop-off. */
    public int remainingCost(FoodOrder order){
        if(order.getStatus()==OrderStatus.DELIVERED||order.getStatus()==OrderStatus.CANCELLED)return 0;
        RiderAgent rider=riders.stream().filter(r->r.load.contains(order)).findFirst().orElse(null);
        if(rider==null)return router.route(grid,order.getRestaurant().location(),order.getDeliveryLocation()).totalCost();
        int total=0;Location from=rider.location();
        for(Stop s:plan(rider.load)){
            total+=router.route(grid,from,s.at()).totalCost();from=s.at();
            if(!s.pickup()&&s.order()==order)return total;
        }
        return total;
    }
    /** Remaining grid cells for one order, counting every stop before its drop-off. */
    public int remainingNodes(FoodOrder order){
        if(order.getStatus()==OrderStatus.DELIVERED||order.getStatus()==OrderStatus.CANCELLED)return 0;
        RiderAgent rider=riders.stream().filter(r->r.load.contains(order)).findFirst().orElse(null);
        if(rider==null)return Math.max(0,router.route(grid,order.getRestaurant().location(),order.getDeliveryLocation()).cells().size()-1);
        int total=0;Location from=rider.location();
        for(Stop s:plan(rider.load)){
            total+=Math.max(0,router.route(grid,from,s.at()).cells().size()-1);from=s.at();
            if(!s.pickup()&&s.order()==order)return total;
        }
        return total;
    }
    public boolean cancelOrder(int id){
        FoodOrder o=byId.get(id);
        if(o==null||o.getStatus()==OrderStatus.OUT_FOR_DELIVERY||o.getStatus()==OrderStatus.DELIVERED||o.getStatus()==OrderStatus.CANCELLED)return false;
        pending.remove(o);
        for(RiderAgent r:riders)if(r.load.remove(o)){
            if(r.load.isEmpty())returnToHub(r);else retarget(r);
        }
        o.setRider(null);
        o.setStatus(OrderStatus.CANCELLED);
        log("Order #"+id+" cancelled");
        dispatch();
        notifyListeners();
        return true;
    }
    public void step(){
        tickCount++;
        List<RiderAgent> stable=riders.stream().sorted(Comparator.comparing(r->r.rider().getName())).toList();
        for(RiderAgent r:stable){
            if(r.phase==RiderAgent.Phase.IDLE)continue;
            if(r.target!=null&&r.location().equals(r.target))arrive(r);
            if(r.phase==RiderAgent.Phase.IDLE)continue;
            if(r.pathIndex<r.path.size()){
                r.previousLocation=r.location();
                r.rider().setLocation(r.path.get(r.pathIndex++));
                r.moveStartedNanos=System.nanoTime();
                if(r.location().equals(r.target))arrive(r);
            }
        }
        dispatch();notifyListeners();
    }
    public void reset(){
        tickCount=0;nextId=1001;orders.clear();byId.clear();pending.clear();events.clear();
        for(int i=0;i<riders.size();i++){
            RiderAgent r=riders.get(i);
            r.rider().setLocation(DemoMapLayout.RIDERS.get(i));r.rider().setAvailable(true);
            r.available=true;r.phase=RiderAgent.Phase.IDLE;r.load.clear();r.target=null;r.targetPickup=false;
            r.path=List.of();r.pathIndex=0;r.previousLocation=r.location();r.moveStartedNanos=0;
        }
        notifyListeners();
    }
    private void log(String e){events.addFirst(e);while(events.size()>50)events.removeLast();} private void notifyListeners(){for(Runnable l:List.copyOf(listeners))l.run();}
}
