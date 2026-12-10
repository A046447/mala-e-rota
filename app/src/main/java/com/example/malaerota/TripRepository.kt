package com.example.malaerota

import android.util.Log
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Local Room is written first; Firestore mirrors each signed-in user's trips and queues offline writes. */
class TripRepository(
    private val database: MalaRotaDatabase,
    private val firestore: FirebaseFirestore?,
    private val ownerUid: String
) {
    private val dao = database.tripDao()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var listener: ListenerRegistration? = null

    fun start(
        onTripsChanged: (List<Trip>) -> Unit,
        onConnectionChanged: (Boolean) -> Unit
    ) {
        scope.launch {
            publishLocalTrips(onTripsChanged)
            val collection = userTripsCollection() ?: return@launch
            withContext(Dispatchers.Main) {
                listener = collection.addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                    if (error != null) {
                        onConnectionChanged(false)
                        return@addSnapshotListener
                    }
                    if (snapshot == null) return@addSnapshotListener

                    onConnectionChanged(!snapshot.metadata.isFromCache)
                    scope.launch {
                        mergeSnapshot(snapshot.documents, snapshot.metadata.isFromCache, collection)
                        publishLocalTrips(onTripsChanged)
                    }
                }
            }
        }
    }

    fun saveTrip(trip: Trip) {
        scope.launch {
            val localRecord = trip.toEntity(ownerUid, pendingSync = true)
            dao.saveTrip(localRecord)
            val collection = userTripsCollection() ?: return@launch
            collection.document(trip.id).set(trip.toCloudMap())
                .addOnSuccessListener {
                    scope.launch { dao.markSynced(ownerUid, trip.id) }
                }
                .addOnFailureListener { error ->
                    // Keep pendingSync=true on failure; a later listener refresh or edit retries it.
                    Log.e("TripRepository", "Firestore save failed for trip ${trip.id}", error)
                }
        }
    }

    fun deleteTrip(tripId: String) {
        scope.launch {
            dao.deleteTrip(ownerUid, tripId)
            userTripsCollection()?.document(tripId)?.delete()
                ?.addOnFailureListener { error ->
                    Log.e("TripRepository", "Firestore deletion failed for trip $tripId", error)
                }
        }
    }

    fun stop() {
        listener?.remove()
        listener = null
        scope.cancel()
    }

    private suspend fun publishLocalTrips(onTripsChanged: (List<Trip>) -> Unit) {
        val trips = dao.getTrips(ownerUid).map(TripEntity::toTrip)
        withContext(Dispatchers.Main) { onTripsChanged(trips) }
    }

    private suspend fun mergeSnapshot(
        documents: List<DocumentSnapshot>,
        snapshotIsFromCache: Boolean,
        collection: com.google.firebase.firestore.CollectionReference
    ) {
        val localById = dao.getTrips(ownerUid).associateBy(TripEntity::id)
        val remoteIds = documents.mapTo(mutableSetOf()) { it.id }

        documents.forEach { document ->
            val remoteTrip = document.toTripOrNull() ?: return@forEach
            val localTrip = localById[remoteTrip.id]
            if (localTrip != null && localTrip.pendingSync && localTrip.updatedAt > remoteTrip.updatedAt) {
                upload(localTrip, collection)
            } else {
                dao.saveTrip(
                    remoteTrip.toEntity(
                        ownerUid = ownerUid,
                        pendingSync = document.metadata.hasPendingWrites()
                    )
                )
            }
        }

        // A server snapshot is authoritative for absent documents. A cache snapshot can be incomplete,
        // so only locally queued writes are pushed while offline.
        localById.values
            .filter { it.id !in remoteIds }
            .filter { !snapshotIsFromCache || it.pendingSync }
            .forEach { upload(it, collection) }
    }

    private fun upload(
        trip: TripEntity,
        collection: com.google.firebase.firestore.CollectionReference
    ) {
        collection.document(trip.id).set(trip.toTrip().toCloudMap())
            .addOnSuccessListener {
                scope.launch { dao.markSynced(ownerUid, trip.id) }
            }
            .addOnFailureListener { error ->
                Log.e("TripRepository", "Firestore upload failed for trip ${trip.id}", error)
            }
    }

    private fun userTripsCollection() = firestore
        ?.collection("users")
        ?.document(ownerUid)
        ?.collection("trips")
}

private fun Trip.toCloudMap(): Map<String, Any> = mapOf(
    "id" to id,
    "destination" to destination,
    "departureDate" to departureDate,
    "returnDate" to returnDate,
    "travelers" to travelers,
    "transport" to transport,
    "departureLocation" to departureLocation,
    "accommodation" to accommodation,
    "budget" to budget,
    "budgetBreakdown" to budgetBreakdown,
    "interests" to interests,
    "pace" to pace,
    "archived" to archived,
    "activities" to activities.map { a -> mapOf(
        "id" to a.id, "day" to a.day, "time" to a.time, "title" to a.title,
        "location" to a.location, "notes" to a.notes
    ) },
    "packingItems" to packingItems.map { item ->
        mapOf("id" to item.id, "name" to item.name, "packed" to item.packed,
            "category" to item.category, "quantity" to item.quantity, "essential" to item.essential,
            "packedQuantity" to item.packedQuantity)
    },
    "expenses" to expenses.map { expense ->
        mapOf(
            "id" to expense.id,
            "description" to expense.description,
            "amount" to expense.amount,
            "category" to expense.category,
            "date" to expense.date
        )
    },
    "reservations" to reservations.map { r -> mapOf(
        "id" to r.id, "title" to r.title, "type" to r.type, "reference" to r.reference,
        "startDate" to r.startDate, "endDate" to r.endDate, "startTime" to r.startTime,
        "endTime" to r.endTime, "address" to r.address, "notes" to r.notes
    ) },
    "updatedAt" to updatedAt
)

private fun DocumentSnapshot.toTripOrNull(): Trip? {
    val destination = getString("destination") ?: return null
    val activities = (get("activities") as? List<*>)
        ?.mapIndexedNotNull { index, value ->
            when (value) {
                is String -> TripActivity(index + 1, title = value)
                is Map<*, *> -> {
                    val title = value["title"] as? String ?: value["name"] as? String ?: return@mapIndexedNotNull null
                    TripActivity(
                        id = (value["id"] as? Number)?.toInt() ?: index + 1,
                        day = ((value["day"] as? Number)?.toInt() ?: 1).coerceAtLeast(1),
                        time = value["time"] as? String ?: "", title = title,
                        location = value["location"] as? String ?: "", notes = value["notes"] as? String ?: ""
                    )
                }
                else -> null
            }
        }.orEmpty()
    val packingItems = (get("packingItems") as? List<*>)
        ?.mapNotNull { value ->
            val item = value as? Map<*, *> ?: return@mapNotNull null
            val id = (item["id"] as? Number)?.toInt() ?: return@mapNotNull null
            val name = item["name"] as? String ?: return@mapNotNull null
            PackingEntry(
                id = id, name = name, packed = item["packed"] as? Boolean ?: false,
                category = item["category"] as? String ?: "Outros",
                quantity = ((item["quantity"] as? Number)?.toInt() ?: 1).coerceAtLeast(1),
                essential = item["essential"] as? Boolean ?: false,
                packedQuantity = ((item["packedQuantity"] as? Number)?.toInt()
                    ?: if (item["packed"] as? Boolean == true) ((item["quantity"] as? Number)?.toInt() ?: 1) else 0)
                    .coerceIn(0, ((item["quantity"] as? Number)?.toInt() ?: 1).coerceAtLeast(1))
            )
        }
        .orEmpty()
    val expenses = (get("expenses") as? List<*>)
        ?.mapNotNull { value ->
            val expense = value as? Map<*, *> ?: return@mapNotNull null
            val id = (expense["id"] as? Number)?.toInt() ?: return@mapNotNull null
            val description = expense["description"] as? String ?: return@mapNotNull null
            val amount = (expense["amount"] as? Number)?.toDouble() ?: return@mapNotNull null
            ExpenseEntry(id = id, description = description, amount = amount,
                category = expense["category"] as? String ?: "Outros",
                date = expense["date"] as? String ?: "")
        }
        .orEmpty()
    val reservations = (get("reservations") as? List<*>)
        ?.mapIndexedNotNull { index, value ->
            val r = value as? Map<*, *> ?: return@mapIndexedNotNull null
            val title = r["title"] as? String ?: return@mapIndexedNotNull null
            ReservationEntry(
                id = (r["id"] as? Number)?.toInt() ?: index + 1,
                title = title, type = r["type"] as? String ?: "Outros",
                reference = r["reference"] as? String ?: "", startDate = r["startDate"] as? String ?: "",
                endDate = r["endDate"] as? String ?: "", notes = r["notes"] as? String ?: "",
                startTime = r["startTime"] as? String ?: "", endTime = r["endTime"] as? String ?: "",
                address = r["address"] as? String ?: ""
            )
        }.orEmpty()

    return Trip(
        id = getString("id") ?: id,
        destination = destination,
        departureDate = getString("departureDate") ?: "",
        returnDate = getString("returnDate") ?: "",
        travelers = (getLong("travelers") ?: 1L).toInt().coerceAtLeast(1),
        transport = getString("transport") ?: "",
        departureLocation = getString("departureLocation") ?: "",
        accommodation = getString("accommodation") ?: "",
        budget = getDouble("budget") ?: 0.0,
        budgetBreakdown = (get("budgetBreakdown") as? Map<*, *>)
            ?.mapNotNull { (key, value) -> (key as? String)?.let { it to ((value as? Number)?.toDouble() ?: 0.0) } }
            ?.toMap().orEmpty(),
        interests = (get("interests") as? List<*>)?.filterIsInstance<String>().orEmpty(),
        pace = getString("pace") ?: "Equilibrado",
        activities = activities,
        packingItems = packingItems,
        expenses = expenses,
        reservations = reservations,
        archived = getBoolean("archived") ?: false,
        updatedAt = getLong("updatedAt") ?: 0L
    )
}
